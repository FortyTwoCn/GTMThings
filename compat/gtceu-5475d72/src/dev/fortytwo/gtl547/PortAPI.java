package dev.fortytwo.gtl547;
import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.api.data.chemical.Element;
import com.gregtechceu.gtceu.api.data.chemical.material.*;
import com.gregtechceu.gtceu.api.data.chemical.material.info.MaterialIconSet;
import com.gregtechceu.gtceu.api.data.chemical.material.properties.OreProperty;
import com.gregtechceu.gtceu.api.data.chemical.material.stack.*;
import com.gregtechceu.gtceu.api.data.tag.TagPrefix;
import com.gregtechceu.gtceu.api.machine.*;
import com.gregtechceu.gtceu.api.machine.trait.notifiable.NotifiableFluidTank;
import com.gregtechceu.gtceu.api.misc.LockableFluidTank;
import com.gregtechceu.gtceu.api.transfer.fluid.CustomFluidTank;
import com.gregtechceu.gtceu.api.recipe.chance.logic.ChanceLogic;
import com.gregtechceu.gtceu.api.recipe.GTRecipeType;
import com.gregtechceu.gtceu.api.registry.GTRegistries;
import com.gregtechceu.gtceu.api.registry.registrate.GTRegistrate;
import com.gregtechceu.gtceu.api.registry.registrate.builder.*;
import com.gregtechceu.gtceu.api.registry.registrate.entry.MachineEntry;
import com.gregtechceu.gtceu.common.data.machines.GTMachineUtils;
import com.gregtechceu.gtceu.api.multiblock.util.AbstractStructureHelper;
import com.gregtechceu.gtceu.api.multiblock.pattern.IBlockPattern;
import com.gregtechceu.gtceu.api.mui.MultiblockSchemaInfo;
import com.gregtechceu.gtceu.utils.lang.GTCustomTooltip;
import net.neoforged.bus.api.*;
import net.neoforged.neoforge.registries.*;
import net.neoforged.neoforge.fluids.FluidStack;
import net.minecraft.world.item.*;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ItemLike;
import java.util.*;
import java.util.function.*;
import java.util.stream.*;
import it.unimi.dsi.fastutil.ints.Int2IntFunction;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import org.apache.commons.lang3.function.TriFunction;
import com.google.common.collect.*;
@SuppressWarnings({"unchecked","rawtypes"})
public final class PortAPI {
 static void init(String cls,String method, boolean instance){
  try {
   Class<?> c=Class.forName(cls);
   c.getMethod(method).invoke(instance?c.getField("INSTANCE").get(null):null);
  }catch(ReflectiveOperationException ex){throw new IllegalStateException("Registering "+cls,ex);}
 }
 static final String CORE="org.gtlcore.gtlcore.", ADD="com.gtladd.gtladditions.common.material.";
 public static void coreBus(IEventBus b){
  b.addListener(EventPriority.LOW,(RegisterEvent e)->{
   if(e.getRegistryKey()==GTRegistries.Keys.ELEMENT)init(CORE+"common.data.GTLElements","init",false);
   if(e.getRegistryKey()==GTRegistries.Keys.TAG_PREFIX)init(CORE+"api.data.tag.GTLTagPrefix","bind",false);
   if(e.getRegistryKey()==GTRegistries.Keys.MATERIAL_ICON_SET){
    init(CORE+"api.data.chemical.material.info.GTLMaterialIconSet","registerIcons",false);
    for(String id:List.of("cosmic","cosmicneutronium","eternity","magmatter","magnetohydrodynamicallyconstrainedstarmatter","spacetime","infinity")){
     var loc=GTCEu.id(id);
     if(!GTRegistries.MATERIAL_ICON_SETS.containsKey(loc))
      Registry.register(GTRegistries.MATERIAL_ICON_SETS,loc,new MaterialIconSet(loc,id.equals("cosmicneutronium")?MaterialIconSet.BRIGHT:MaterialIconSet.DULL));
    }
   }
   if(e.getRegistryKey()==GTRegistries.Keys.MATERIAL)init(CORE+"common.data.GTLMaterials","init",false);
  });
 }
 public static void addBus(IEventBus b){
  b.addListener(EventPriority.LOW,(RegisterEvent e)->{
   if(e.getRegistryKey()==GTRegistries.Keys.ELEMENT)init(ADD+"GTLAddElements","init",true);
   if(e.getRegistryKey()==GTRegistries.Keys.MATERIAL){init(ADD+"MaterialModify","init",true);init(ADD+"GTLAddMaterial","init",true);}
  });
 }
 public static Material nullableMaterial(Holder<Material> h){return h==null?null:h.value();}
 public static MaterialIconSet lookupIcon(String s){return GTRegistries.MATERIAL_ICON_SETS.get(GTCEu.id(s));}
 public static MaterialIconSet lookupIcon(String s,MaterialIconSet p){return lookupIcon(s);}
 public static Element elementRegister(long p,long n,double life,String decay,String name,String symbol,boolean isotope){
  return Registry.register(GTRegistries.ELEMENTS, GTCEu.id(name.toLowerCase(Locale.ROOT)),new Element(p,n,life,decay,name,symbol,isotope));
 }
 public static Material buildAndRegister(MaterialBuilder b){return GTRegistries.MATERIALS.register(b.createMaterial());}
 public static MaterialBuilder components(MaterialBuilder b,Object[] values){
  Object[] copy=values.clone();
  for(int i=0;i<copy.length;i+=2)if(copy[i] instanceof Material m)copy[i]=m.getRegistryHolder();
  return b.components(copy);
 }
 public static MaterialBuilder element(MaterialBuilder b,Element m){return b.element(GTRegistries.ELEMENTS.wrapAsHolder(m));}
 public static Holder<MaterialIconSet> asIcon(MaterialIconSet m){return m==null?null:GTRegistries.MATERIAL_ICON_SETS.wrapAsHolder(m);}
 public static MaterialBuilder iconSet(MaterialBuilder b,MaterialIconSet m){return b.iconSet(asIcon(m));}
 public static MaterialBuilder addOreByproducts(MaterialBuilder b,Material[] ms){return b.oreByproducts(Arrays.stream(ms).map(Material::getRegistryHolder).toArray(Holder[]::new));}
 public static Material setComponents(Material m, MaterialStack[] v){m.getMaterialInfo().setComponents(Arrays.stream(v).map(s->new DeferredMaterialStack(s::material,s.amount())).toList());return m;}
 public static List<Material> getOreByProducts(OreProperty v){
  return new AbstractList<Material>(){
   public Material get(int i){return v.getOreByProducts().get(i).value();}
   public int size(){return v.getOreByProducts().size();}
   public void clear(){v.setOreByProducts(List.of());}
   public void add(int i,Material m){var l=new ArrayList<>(v.getOreByProducts().stream().toList());l.add(i,m.getRegistryHolder());v.setOreByProducts(l);}
  };
 }
 public static void setOreByProducts(OreProperty v,Material[] a){v.setOreByProducts(Arrays.stream(a).map(Material::getRegistryHolder).toList());}
 public static void prefixsetIgnored(TagPrefix p, Material m, Supplier[] sup){
  Holder[] targets=Arrays.stream(sup).map(s->s instanceof Holder h?h:Holder.direct((ItemLike)s.get())).toArray(Holder[]::new);
  if(p.isBlockTagPrefix())p.setIgnoredBlock(m,targets);
  else p.setIgnored(m,targets);
 }
 public static Collection<TagPrefix> prefixvalues(){return GTRegistries.TAG_PREFIXES.stream().toList();}
 public static TagPrefix prefixget(String n){
  var id=n.contains(":")?ResourceLocation.tryParse(n):GTCEu.id(com.google.common.base.CaseFormat.LOWER_CAMEL.to(com.google.common.base.CaseFormat.LOWER_UNDERSCORE,n));
  var p=id==null?null:GTRegistries.TAG_PREFIXES.get(id);
  return p!=null?p:GTRegistries.TAG_PREFIXES.stream().filter(t->t.name.equals(n)).findFirst().orElse(null);
 }
 public static ResourceLocation chanceId(){return GTCEu.id("long_or");}
 public static Component getTranslation(ChanceLogic l){return Component.translatable(l.getLanguageKey());}
 public static List<Component> getMultiLang(String s){
  List<Component> out=new ArrayList<>();
  if(net.minecraft.locale.Language.getInstance().has(s))out.add(Component.translatable(s));
  else for(int i=0;net.minecraft.locale.Language.getInstance().has(s+"."+i);i++)out.add(Component.translatable(s+"."+i));
  return out;
 }
 public static boolean isLocked(NotifiableFluidTank t){return t instanceof LockableFluidTank l&&l.isLocked();}
 public static CustomFluidTank getLockedFluid(NotifiableFluidTank t){return ((LockableFluidTank)t).getLockedFluid();}
 public static void setLocked(NotifiableFluidTank t,boolean b){if(t instanceof LockableFluidTank l)l.setLocked(b);}
 public static void setLocked(NotifiableFluidTank t,boolean b,FluidStack s){if(t instanceof LockableFluidTank l)l.setLocked(b,s);}
 public static MachineBuilder recipeType(MachineBuilder b,Supplier s){
  if(s.getClass().getName().contains("GTLGCYMMachinePolicies$$Lambda"))b.recipeType(DeferredHolder.create(net.minecraft.core.registries.Registries.RECIPE_TYPE,GTCEu.id("lightning_processor")));
  else b.recipeType((DeferredHolder)s);
  return b;
 }
 public static MachineBuilder recipeTypes(MachineBuilder b,Supplier[] s){b.recipeTypes(Arrays.copyOf(s,s.length,DeferredHolder[].class));return b;}
 public static MultiblockMachineBuilder partAppearance(MultiblockMachineBuilder b,TriFunction f){return b.partAppearance((a,p,d)->(net.minecraft.world.level.block.state.BlockState)f.apply(a,p,d));}
 public static MultiblockMachineBuilder additionalDisplay(MultiblockMachineBuilder b,BiFunction f){return b.additionalDisplay((a,p)->(List)f.apply(a,p));}
 public static BiFunction getAdditionalDisplay(MultiblockMachineDefinition d){
  return (BiFunction<com.gregtechceu.gtceu.api.machine.multiblock.MultiblockControllerMachine,brachy.modularui.value.sync.PanelSyncManager,List<?>>)d.getAdditionalDisplay()::getAdditionalWidgets;
 }
 static final Map<GTCustomTooltip,BiConsumer> callbacks=new WeakHashMap<>();
 public static Consumer<GTCustomTooltip<ItemStack>> consumer(Consumer<List<Component>> old){return tt->tt.customTooltipProvider((stack,ctx,list)->old.accept(list));}
 static final Map<GTCustomTooltip,List<Supplier>> tips=new WeakHashMap<>();
 public static MachineBuilder tooltips(MachineBuilder b,Component[] s){b.tooltips(s);return b;}
 public static MachineBuilder tooltips(MachineBuilder b,Supplier[] s){
  for(Supplier a:s){tips.computeIfAbsent(b.tooltip(),k->new ArrayList<>()).add(a);b.tooltip().tooltip(obj->(Component)a.get());}return b;
 }
 public static MachineBuilder tooltipBuilder(MachineBuilder b,BiConsumer f){callbacks.put(b.tooltip(),f); b.tooltip().customTooltipProvider((s,c,t)->{if(f!=null)f.accept(s,t);});return b;}
 public static BiConsumer proptooltipBuilder(MachineDefinition.Properties p){return callbacks.get(p.tooltip());}
 public static MachineDefinition.Properties proptooltipBuilder(MachineDefinition.Properties p,BiConsumer f){
  callbacks.put(p.tooltip(),f);p.tooltip().customTooltipProvider((s,c,t)->{if(f!=null)f.accept(s,t);});return p;
 }
 public static List<Supplier> proptooltips(MachineDefinition.Properties p){return tips.computeIfAbsent(p.tooltip(),k->new ArrayList<>());}
 public static MachineEntry registerLargeTurbine(GTRegistrate r,String s,int t,Supplier a,Supplier b,Supplier c,ResourceLocation x,ResourceLocation y){
  return GTMachineUtils.registerLargeTurbine(r,s,t,(DeferredHolder)a,b,c,x,y);
 }
 public static MachineEntry[] registerSimpleGenerator(GTRegistrate r,String s,Supplier t,Int2IntFunction f,float x,int[] tiers){
  return GTMachineUtils.registerSimpleGenerator(r,s,(DeferredHolder)t,true,f,x,tiers);
 }
 public static Supplier[] workableTiered(int tier,long voltage,long storage,Supplier<GTRecipeType> type,long tank,boolean input){
  return Arrays.stream(GTMachineUtils.workableTiered(tier,storage,type,tank,input)).map(t->(Supplier<Component>)()->{var c=t.get(ItemStack.EMPTY);return c==null?Component.empty():c;}).toArray(Supplier[]::new);
 }
 static final class Preview {
  final MultiblockSchemaInfo info=new MultiblockSchemaInfo(null);
  final HashBasedTable prefs=HashBasedTable.create();
 }
 static final Map<AbstractStructureHelper,Preview> previews=Collections.synchronizedMap(new WeakHashMap<>());
 static Preview preview(AbstractStructureHelper h){return previews.computeIfAbsent(h,k->new Preview());}
 public static Table getMinMaxPreferences(AbstractStructureHelper h){return preview(h).info.getMinMaxPreferences();}
 public static HashBasedTable getBlockPreferences(AbstractStructureHelper h){return preview(h).prefs;}
 public static void populate(AbstractStructureHelper h,Map out,IBlockPattern p,Long2ObjectMap map,Direction front,Direction up,boolean flip){
  var v=preview(h);
  if(p instanceof com.gregtechceu.gtceu.api.multiblock.pattern.BlockPattern pattern){
   pattern.getPredicates().char2ObjectEntrySet().forEach(e->{
    var choices=v.prefs.row(e.getValue()).values();
    if(!choices.isEmpty())v.info.getBlockPreferences().put(e.getCharKey(),(com.gregtechceu.gtceu.api.multiblock.util.BlockInfo)choices.iterator().next());
   });
  }
  Object2ObjectOpenHashMap converted=new Object2ObjectOpenHashMap();
  if(map!=null)map.forEach((k,b)->converted.put(BlockPos.of((Long)k),b));
  h.populate(v.info,out,p,converted,front,up,flip);
 }
}
