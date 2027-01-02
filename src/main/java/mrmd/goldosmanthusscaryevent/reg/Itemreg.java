package mrmd.goldosmanthusscaryevent.reg;

import mrmd.goldosmanthusscaryevent.mec.item.HandLight;
import mrmd.goldosmanthusscaryevent.mec.item.IdcarItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import  static mrmd.goldosmanthusscaryevent.MainClass.MODID;

public class Itemreg {


    public static final DeferredRegister.Items a = DeferredRegister.createItems(MODID);

    public static final DeferredItem<BlockItem> iron_door_item = a.registerSimpleBlockItem("iron_door", Block.iron_door, new net.minecraft.world.item.Item.Properties());

    public static final DeferredItem<BlockItem> desk_item = a.registerSimpleBlockItem("desk", Block.desk, new net.minecraft.world.item.Item.Properties());

    public static final DeferredItem<BlockItem> stool_item = a.registerSimpleBlockItem("stool", Block.stool, new net.minecraft.world.item.Item.Properties());

    public static final DeferredItem<HandLight> LIGHT = a.register("light", ()-> new HandLight(new Item.Properties()));

    public static final DeferredItem<IdcarItem> IDCAR = a.register("idcar", () -> new IdcarItem(new Item.Properties().rarity(Rarity.COMMON)));
    public static final DeferredItem<DeferredSpawnEggItem> TZR_EGG = a.register("tzr_spawn_egg",
            () -> new DeferredSpawnEggItem(Entity.tzr, 0x1f1f1f, 0xd9c7a3, new Item.Properties()));

    public static final DeferredItem<DeferredSpawnEggItem> KZX_EGG = a.register("kzx_spawn_egg",
            () -> new DeferredSpawnEggItem(Entity.kzx, 0x8a7a55, 0x3a2f22, new Item.Properties()));

    public static void r(IEventBus b){
        a.register(b);
    }
}
