# GTCEu 5475d72 兼容构建

这套构建用于 Minecraft 1.21.1 和 NeoForge 21.1.269，目标为 [GregTech-Modern 5475d72](https://github.com/FortyTwoCn/GregTech-Modern/commit/5475d7248c31a404fda983d7a31905e914525b4e)。原有 Gradle 构建保持独立。此目录的工具通过 ASM 迁移指定发行版的调用点，编译替换类，输出四个配套 JAR。工具仅在构建时运行。

## 目录与依赖

将以下三个仓库的 `compat/neoforge-1.21.1-269` 分支检出到同一父目录，保留各仓库名。也可以用 `--core` 和 `--additions` 指定另外两个仓库的根目录。

- GTMThings 提供构建入口、GTCEu 字段和方法适配以及运行时的 `PortAPI`。从目标 GT JAR 读取 911 个注册表字段的描述符，构建结束时检查所需桥接方法。
- [GTLCore](https://github.com/FortyTwoCn/GTLCore/tree/compat/neoforge-1.21.1-269/compat/gtceu-5475d72) 提供材料图标、标签、配方查找、线缆配方、Mixin 和客户端兼容修复。
- [GTLAdditions](https://github.com/FortyTwoCn/GTLAdditions/tree/compat/neoforge-1.21.1-269/compat/gtceu-5475d72) 把元素和材料初始化转到注册事件。

使用 Python 3.8+、JDK 21 和 [inputs.json](inputs.json) 指定的四个原始发行文件。脚本校验输入文件和 GTCEu 的 SHA-256。请勿把已处理的 JAR 用作输入。外部依赖和原始 JAR 均需自行准备。

`--classpath` 传入绝对路径组成的开发类路径。使用 Mojang 映射的 Minecraft 1.21.1、NeoForge 开发库、GTCEu 的嵌套依赖、ModularUI 3.3.1-SNAPSHOT、LDLib、AE2、Mixin、ASM 9.10.1（含 tree 和 commons）及其依赖。脚本自动加入 GTCEu 和四个原始 JAR。可使用带 Class-Path 清单的类路径 JAR。验证构建使用 Dragonwell 21.0.6.0.6、NeoForge 21.1.251 开发库，游戏运行环境为 21.1.269。

## 构建与核对

在本目录运行以下命令，指定一个尚不存在的输出目录。

```text
python -X utf8 build.py --jdk "<JDK21>" --gtceu "<GTCEu 5475d72 JAR>" --inputs "<原件目录>" --classpath "<开发类路径>" --output "<新输出目录>" --verify
```

`--verify` 对解压后的每个文件计算摘要，按路径排序比对 269 实测版本。开发时可省略该选项以允许源码修改产生不同结果。所有构建都会校验输入、ZIP 完整性以及桥接类归属。

将生成的四个包配套替换对应原件。只有 `gtmthings.jar` 内含 `dev.fortytwo.gtl547.PortAPI`，其他包会调用它。内部模组版本沿用原版，切勿与原件重复启用。GTLCore 含 AE2 数据包改动，联机前应在两端同步并单独验证。
