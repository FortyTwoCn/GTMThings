import org.objectweb.asm.*;
import org.objectweb.asm.commons.*;
import org.objectweb.asm.tree.*;
import static org.objectweb.asm.Opcodes.*;
import java.io.*;
import java.util.*;
import java.util.zip.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
public class Port {
 static final String G="com/gregtechceu/gtceu/", A=G+"api/", M=A+"data/chemical/material/Material", B=M+"Builder", P=A+"data/tag/TagPrefix", H="net/minecraft/core/Holder", R=A+"registry/registrate/", D="net/neoforged/neoforge/registries/DeferredHolder", I=A+"data/chemical/material/info/MaterialIconSet", MB=R+"builder/MachineBuilder", MM=R+"builder/MultiblockMachineBuilder", S="java/util/function/Supplier", BI="dev/fortytwo/gtl547/PortAPI";
 static Map<String,String> rename=Map.of(G+"utils/FormattingUtil",G+"utils/lang/FormattingUtil",M+"$Builder",B,A+"item/component/ISpoilableItem",A+"item/spoilage/ISpoilableItem",A+"item/component/SpoilContext",A+"item/spoilage/SpoilContext");
 static Map<String,String> fields=new HashMap<>();
 static Set<String> need=new TreeSet<>();
 static int edits;
 static String t(String n){return "L"+n+";";}
 static AbstractInsnNode call(String method,String desc){return new MethodInsnNode(INVOKESTATIC,BI,method,desc,false);}
 static void wrap(MethodInsnNode q,String name) {
  if(q.getOpcode()!=INVOKESTATIC) q.desc="("+t(q.owner)+q.desc.substring(1);
  q.itf=false;q.setOpcode(INVOKESTATIC);q.owner=BI;q.name=name;need.add(name+q.desc);edits++;
 }
 static void change(MethodNode m, MethodInsnNode q,String owner){
  String a=q.owner, n=q.name, d=q.desc;InsnList ins=m.instructions;
  if(a.equals(G+"common/item/behavior/TooltipBehavior")&&n.equals("<init>")&&d.equals("(Ljava/util/function/Consumer;)V")){
   ins.insertBefore(q,call("consumer","(Ljava/util/function/Consumer;)Ljava/util/function/Consumer;"));
  }else if(a.equals(B)) {
   if(n.equals("buildAndRegister")||n.equals("addOreByproducts")||n.equals("element")||n.equals("iconSet")||n.equals("components"))wrap(q,n);
  }else if(a.equals(G+"common/data/GTElements")&&n.equals("createAndRegister"))wrap(q,"elementRegister");
  else if(a.equals(P)&&Set.of("values","get","setIgnored").contains(n))wrap(q,"prefix"+n);
  else if(a.endsWith("/OreProperty")&&Set.of("getOreByProducts","setOreByProducts").contains(n))wrap(q,n);
  else if(a.equals(M)&&n.equals("setComponents"))wrap(q,n);
  else if((n.equals("getDirectSmeltResult")&&a.endsWith("/OreProperty")||n.equals("getMagneticMaterial")&&a.endsWith("/IngotProperty")||n.equals("getMaterial")&&a.endsWith("/ICoilType"))&&d.equals("()"+t(M))){
   q.desc="()"+t(H);ins.insert(q,call("nullableMaterial","("+t(H)+")"+t(M)));
  }else if(a.endsWith("/ModularSlot")&&n.equals("<init>")&&d.equals("(Lnet/neoforged/neoforge/items/IItemHandler;I)V")){
   String h="net/neoforged/neoforge/items/IItemHandlerModifiable";
   ins.insertBefore(q,new InsnNode(SWAP));ins.insertBefore(q,new TypeInsnNode(CHECKCAST,h));ins.insertBefore(q,new InsnNode(SWAP));q.desc="("+t(h)+"I)V";
  }else if(a.equals(MB)||a.equals(MM)){
   if(n.equals("langValue"))q.name="lang";
   if(Set.of("recipeType","recipeTypes","tooltipBuilder","tooltips").contains(n)){
    q.owner=MB;wrap(q,n);
   }else if(n.equals("partAppearance")||n.equals("additionalDisplay"))wrap(q,n);
  }else if(a.endsWith("/GTMachineUtils$SimpleMachineBuilder")&&n.equals("<init>")){
   ins.insertBefore(q,new TypeInsnNode(CHECKCAST,D));q.desc=d.replace(t(S),t(D));
  }else if(a.endsWith("/GTMachineUtils")&&Set.of("registerLargeTurbine","registerSimpleGenerator","workableTiered").contains(n))wrap(q,n);
  else if(a.equals(A+"machine/MultiblockMachineDefinition")&&n.equals("getAdditionalDisplay"))wrap(q,n);
  else if(a.endsWith("MachineDefinition$Properties")&&Set.of("tooltipBuilder","tooltips").contains(n)){
   q.owner=A+"machine/MachineDefinition$Properties";wrap(q,"prop"+n);
  }else if(a.endsWith("/NotifiableFluidTank")&&Set.of("setLocked","isLocked","getLockedFluid").contains(n))wrap(q,n);
  else if(a.endsWith("/AbstractStructureHelper")&&Set.of("populate","getBlockPreferences","getMinMaxPreferences").contains(n))wrap(q,n);
  else if(a.equals(A+"multiblock/error/PatternError")&&n.equals("getPos"))q.name="pos";
  else if(a.equals(A+"recipe/chance/logic/ChanceLogic")){
   if(n.equals("getTranslation"))wrap(q,n);
   if(n.equals("<init>")&&d.equals("()V")){ins.insertBefore(q,call("chanceId","()Lnet/minecraft/resources/ResourceLocation;"));q.desc="(Lnet/minecraft/resources/ResourceLocation;)V";}
  }else if(a.endsWith("/GTMuiWidgets")&&n.equals("createFilterRow"))q.desc=d.replace("factory/SidedPosGuiData","factory/GuiData");
  else if(a.endsWith("/LangHandler")&&n.equals("getMultiLang"))wrap(q,n);
  else if(a.equals(I)&&n.equals("<init>")&&d.contains(t(I))){
   if(d.endsWith("Z)V"))ins.insertBefore(q,new InsnNode(SWAP));
   ins.insertBefore(q,call("asIcon","("+t(I)+")"+t(H)));
   if(d.endsWith("Z)V"))ins.insertBefore(q,new InsnNode(SWAP));
   q.desc=d.replace(t(I),t(H));
  }
 }
 static byte[] port(byte[] input){
  var reader=new ClassReader(input);ClassNode c=new ClassNode();
  reader.accept(new ClassRemapper(c,new SimpleRemapper(rename)), ClassReader.EXPAND_FRAMES);
  GTLCoreAdapter.prepare(c);
  GTLAdditionsAdapter.prepare(c);
  boolean core=c.name.equals("org/gtlcore/gtlcore/common/CommonProxy");
  var accessors=new HashMap<String,MethodNode>();
  for(MethodNode m:c.methods){
   InsnList l=m.instructions;
   GTLCoreAdapter.prepareMethod(c,m);
   for(AbstractInsnNode x:l.toArray()){
    if(x instanceof FieldInsnNode f&&f.getOpcode()==GETSTATIC){
     if(c.name.endsWith("/NumberEntryWidgetMixin")&&f.name.equals("STEPS"))f.name="STEPS_1000";
     if(f.owner.endsWith("/GTLMaterialIconSet")&&fields.containsKey(I+"."+f.name))f.owner=I;
     String desc=fields.get(f.owner+"."+f.name);
     if(desc!=null&&!desc.equals(f.desc)){
      var d=f.desc;
      String method="gtl547$"+f.owner.substring(f.owner.lastIndexOf('/')+1)+"$"+f.name;
      var fn=accessors.computeIfAbsent(method,k->{
       var gen=new MethodNode(ACC_PRIVATE|ACC_STATIC|ACC_SYNTHETIC,k,"()"+d,null,null);
       gen.visitFieldInsn(GETSTATIC,f.owner,f.name,desc);
       gen.visitMethodInsn(INVOKEINTERFACE,H,"value","()Ljava/lang/Object;",true);
       gen.visitTypeInsn(CHECKCAST,Type.getType(d).getInternalName());gen.visitInsn(ARETURN);return gen;
      });
      l.set(x,new MethodInsnNode(INVOKESTATIC,c.name,fn.name,fn.desc,(c.access&ACC_INTERFACE)!=0));edits++;
     }
    }else if(x instanceof MethodInsnNode q){
     if(core&&m.name.equals("<init>")){
      if(q.name.equals("registerElements")){l.set(x,new InsnNode(POP));continue;}
      if(q.name.equals("init")&&q.owner.endsWith("/GTLMaterials")){l.remove(x);continue;}
     }
     change(m,q,c.name);
    }
    if(core&&m.name.equals("<init>")&&x.getOpcode()==RETURN){
      l.insertBefore(x,new VarInsnNode(ALOAD,1));l.insertBefore(x,call("coreBus","(Lnet/neoforged/bus/api/IEventBus;)V"));
    }
   }
  }
  c.methods.addAll(accessors.values());
  var w=new ClassWriter(ClassWriter.COMPUTE_MAXS);c.accept(w);return w.toByteArray();
 }
 // Derive holder descriptors directly from the target GTCEu JAR.
 static void readFields(Path gt) throws IOException {
  try (ZipFile jar = new ZipFile(gt.toFile())) {
   for (String name : List.of(G+"common/data/GTMaterials", G+"common/data/GTElements", I, P)) {
    var node = new ClassNode();
    try (var input = jar.getInputStream(jar.getEntry(name+".class"))) {
     new ClassReader(input).accept(node, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG);
    }
    for (var field : node.fields) {
     if (field.desc.matches(".*L.*/(RegistryEntry|MaterialRegistryEntry|TagPrefixEntry|Holder);"))
      fields.put(name+"."+field.name, field.desc);
    }
   }
  }
  if (fields.size()!=911) throw new IllegalStateException("Unexpected GTCEu holder count: "+fields.size());
 }
 static void verifyBridge(Path classes) throws IOException {
  var bridge = new ClassNode();
  new ClassReader(Files.readAllBytes(classes.resolve(BI+".class"))).accept(bridge, ClassReader.SKIP_CODE);
  for (var method : bridge.methods) need.remove(method.name+method.desc);
  if (!need.isEmpty()) throw new IllegalStateException("Missing runtime methods: " + need);
 }
 public static void main(String[] args)throws Exception{
  Path root=Path.of("."), cls=root.resolve("out");
  readFields(Path.of(args[0]));
  for(int i=1;i<args.length;i+=2){
   String id=args[i];var output=root.resolve("patched").resolve(id+".jar");
   int count=0;edits=0;
   try(var input=new ZipFile(args[i+1]);var out=new ZipOutputStream(new BufferedOutputStream(Files.newOutputStream(output)))){
    var extra=cls.resolve(switch(id){case "gtmthings"->"dev";case "gtlcore"->"org";case "gtladditions"->"com";default->"no";});
    out.setLevel(2);var en=input.entries();
    while(en.hasMoreElements()){
     var e=en.nextElement();String n=e.getName();if(e.isDirectory())continue;
     if(Files.exists(cls.resolve(n))&&cls.resolve(n).startsWith(extra))continue;
     byte[] b=input.getInputStream(e).readAllBytes();
     if(n.endsWith(".class")){b=port(b);count++;}
     if(n.equals("META-INF/neoforge.mods.toml"))b=new String(b,StandardCharsets.UTF_8).replace("[19.5.1,19.6)","[19.5.1,19.7)").getBytes(StandardCharsets.UTF_8);
     if(Files.isRegularFile(root.resolve("resources").resolve(id).resolve(n)))b=Files.readAllBytes(root.resolve("resources").resolve(id).resolve(n));
     out.putNextEntry(new ZipEntry(n));out.write(b);out.closeEntry();
    }
    if(Files.isDirectory(extra))try(var stream=Files.walk(extra)){for(var f:stream.filter(Files::isRegularFile).toList()){
     out.putNextEntry(new ZipEntry(cls.relativize(f).toString().replace('\\','/')));Files.copy(f,out);out.closeEntry();}}
   }
   System.out.println(id+" classes="+count+" changes="+edits);
  }
  verifyBridge(cls);
 }
}
