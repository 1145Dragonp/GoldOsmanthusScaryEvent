package mrmd.goldosmanthusscaryevent.reg;

import mrmd.goldosmanthusscaryevent.mec.block.DeskBlock;
import mrmd.goldosmanthusscaryevent.mec.block.GoseDoorBlock;
import mrmd.goldosmanthusscaryevent.mec.block.StoolBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;
import  static mrmd.goldosmanthusscaryevent.MainClass.MODID;
public class Block {


    public static final DeferredRegister.Blocks a = DeferredRegister.createBlocks(MODID);

    public static final DeferredBlock<GoseDoorBlock> iron_door = a.register("iron_door",
            () -> new GoseDoorBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .requiresCorrectToolForDrops()
                    .strength(5.0F)
                    .noOcclusion()
                    .pushReaction(PushReaction.DESTROY)));

    public static final DeferredBlock<DeskBlock> desk = a.register("desk",
            () -> new DeskBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(1.5F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()));

    public static final DeferredBlock<StoolBlock> stool = a.register("stool",
            () -> new StoolBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(1.5F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()));

    public static void r(IEventBus b){
        a.register(b);
    }
}
