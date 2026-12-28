"""Build the GregTech 5475d72 compatibility jars from three sibling checkouts."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import shutil
import subprocess
import tempfile
import zipfile

ROOT = Path(__file__).resolve().parent
WORKSPACE = ROOT.parents[2]
GT_SHA256 = '51c67d121d77d65c6e5e9118460b8ae1d1c07fd4875cc88b3eb913caf747f527'
EXPECTED = {
    'gtmthings': 'd4f2d553b9d1d71ad02ea8192c04c207344308626fcda83b2e4e556077a8cea7',
    'gtlcore': '45fb6afd41f2ff52677ffceae49147a83cbaa826641077dfe7ff887eaced934f',
    'gtladditions': '8a3aff1e716b61f8ba7fbc97977c96da97b0c2163e9570d98a5ee1b95afcb709',
    'wildcard_pattern': '1144c66e4a1e60aa590e86ada206ecaca465f34f0d6b0921401b9064b398d3c3',
}


def payload_digest(jar):
    """Fingerprint uncompressed files, independent of ZIP timestamps and order."""
    digest = hashlib.sha256()
    for name in sorted(jar.namelist()):
        digest.update(name.encode('utf8') + b'\0' + hashlib.sha256(jar.read(name)).digest())
    return digest.hexdigest()


def checked(path, digest):
    path = path.resolve()
    if hashlib.sha256(path.read_bytes()).hexdigest() != digest:
        raise ValueError(f'Unexpected build of {path.name}')
    return path


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--jdk', required=True, type=Path)
    parser.add_argument('--gtceu', required=True, type=Path)
    parser.add_argument('--inputs', required=True, type=Path)
    parser.add_argument('--classpath', required=True, help='Development classpath, with absolute paths')
    parser.add_argument('--output', required=True, type=Path)
    parser.add_argument('--verify', action='store_true', help='Require the tested 269 payloads')
    parser.add_argument('--core', type=Path, default=WORKSPACE / 'GTLCore')
    parser.add_argument('--additions', type=Path, default=WORKSPACE / 'GTLAdditions')
    args = parser.parse_args()
    jdk = args.jdk.resolve() / 'bin'
    core = args.core.resolve() / 'compat' / ROOT.name
    additions = args.additions.resolve() / 'compat' / ROOT.name
    gt = checked(args.gtceu, GT_SHA256)
    inputs = json.loads((ROOT / 'inputs.json').read_text('utf8'))
    jars = {key: checked(args.inputs / spec['filename'], spec['sha256'])
            for key, spec in inputs.items()}
    sources = [file for repo in (ROOT, core, additions) for folder in ('src', 'tools')
               for file in sorted((repo / folder).rglob('*.java'))]
    classpath = os.pathsep.join(map(str, [gt, *jars.values(), args.classpath]))
    if args.output.exists():
        parser.error('Select a new output directory to keep previous builds intact')
    args.output.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(dir=args.output.parent) as tmp:
        temp = Path(tmp).resolve()
        patched = temp / 'patched'
        patched.mkdir()
        (temp / 'out').mkdir()
        config = temp / 'resources' / 'gtlcore' / 'gtlcore.mixin.json'
        config.parent.mkdir(parents=True)
        # Keep the resource identical across checkouts with different line endings.
        data = (core / 'resources' / config.name).read_text('utf8')
        json.loads(data)
        config.write_bytes(data.replace('\n', '\r\n').encode('utf8'))
        subprocess.run([str(jdk / 'javac'), '-J-Dfile.encoding=UTF-8', '-encoding', 'UTF-8',
                        '--release', '21', '-proc:none', '-cp', classpath,
                        '-d', 'out', *map(str, sources)], cwd=temp, check=True)
        subprocess.run([str(jdk / 'java'), '-cp', 'out' + os.pathsep + classpath,
                        'Port', str(gt), *[arg for key, jar in jars.items() for arg in (key, str(jar))]],
                       cwd=temp, check=True)
        for key in jars:
            with zipfile.ZipFile(patched / (key + '.jar')) as jar:
                if jar.testzip() is not None:
                    raise ValueError(f'Corrupt output for {key}')
                bridge = 'dev/fortytwo/gtl547/PortAPI.class' in jar.namelist()
                if bridge != (key == 'gtmthings'):
                    raise ValueError(f'Unexpected bridge placement in {key}')
                if args.verify and payload_digest(jar) != EXPECTED[key]:
                    raise ValueError(f'{key} differs from the tested build. Check JDK and classpath.')
                print(key, len(jar.namelist()), 'entries', 'verified' if args.verify else 'built')
        shutil.copytree(patched, args.output)


if __name__ == '__main__':
    main()
