package mrmd.goldosmanthusscaryevent.reg;

import mrmd.goldosmanthusscaryevent.str.worldgen.SchoolPiece;
import mrmd.goldosmanthusscaryevent.str.worldgen.SchoolStructure;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import static mrmd.goldosmanthusscaryevent.MainClass.MODID;

/**
 * 世界生成自定义类型注册：学校结构的 {@link StructureType} 与部件 {@link StructurePieceType}。
 * <p>
 * 结构本体（{@code gose:school}）由数据包 {@code worldgen/structure/school.json} 解码，不在此注册。
 */
public class WorldgenReg {

    public static final DeferredRegister<StructureType<?>> TYPES =
            DeferredRegister.create(Registries.STRUCTURE_TYPE, MODID);

    public static final DeferredRegister<StructurePieceType> PIECES =
            DeferredRegister.create(Registries.STRUCTURE_PIECE, MODID);

    public static final DeferredHolder<StructureType<?>, StructureType<SchoolStructure>> SCHOOL_TYPE =
            TYPES.register("school", () -> () -> SchoolStructure.CODEC);

    public static final DeferredHolder<StructurePieceType, StructurePieceType> SCHOOL_PIECE =
            PIECES.register("school_piece",
                    () -> (StructurePieceType.StructureTemplateType) SchoolPiece::new);

    public static void r(IEventBus bus) {
        TYPES.register(bus);
        PIECES.register(bus);
    }
}
