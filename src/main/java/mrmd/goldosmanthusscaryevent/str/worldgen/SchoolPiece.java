package mrmd.goldosmanthusscaryevent.str.worldgen;

import mrmd.goldosmanthusscaryevent.reg.WorldgenReg;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockIgnoreProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

/**
 * 学校建筑的单体部件：模板以 {@link Rotation#NONE} 固定朝向放置，不做世界生成随机四向旋转。
 */
public class SchoolPiece extends TemplateStructurePiece {

    private static StructurePlaceSettings settings() {
        return new StructurePlaceSettings()
                .setRotation(Rotation.NONE)
                .setMirror(Mirror.NONE)
                .addProcessor(BlockIgnoreProcessor.STRUCTURE_BLOCK);
    }

    public SchoolPiece(StructureTemplateManager manager, ResourceLocation location, BlockPos pos) {
        super(WorldgenReg.SCHOOL_PIECE.get(), 0, manager, location, location.toString(), settings(), pos);
    }

    public SchoolPiece(StructureTemplateManager manager, CompoundTag tag) {
        super(WorldgenReg.SCHOOL_PIECE.get(), tag, manager, rl -> settings());
    }

    @Override
    protected void handleDataMarker(String name, BlockPos pos, ServerLevelAccessor level, RandomSource random, BoundingBox box) {
        // 学校模板没有 DATA 标记方块，留空。
    }
}
