package mrmd.goldosmanthusscaryevent.str.worldgen;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import mrmd.goldosmanthusscaryevent.reg.WorldgenReg;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.heightproviders.HeightProvider;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Optional;

/**
 * 学校结构：绕开 {@code JigsawPlacement} 的随机朝向，直接用 {@link SchoolPiece} 以固定 {@code Rotation.NONE}
 * 放置 {@code gose:school} 模板。
 */
public class SchoolStructure extends Structure {

    public static final ResourceLocation TEMPLATE = ResourceLocation.fromNamespaceAndPath("gose", "school");

    public static final MapCodec<SchoolStructure> CODEC = RecordCodecBuilder.<SchoolStructure>mapCodec(
            b -> b.group(
                    settingsCodec(b),
                    HeightProvider.CODEC.fieldOf("start_height").forGetter(s -> s.startHeight),
                    Heightmap.Types.CODEC.optionalFieldOf("project_start_to_heightmap").forGetter(s -> s.projectHeightmap)
            ).apply(b, SchoolStructure::new)
    );

    private final HeightProvider startHeight;
    private final Optional<Heightmap.Types> projectHeightmap;

    public SchoolStructure(StructureSettings settings, HeightProvider startHeight, Optional<Heightmap.Types> projectHeightmap) {
        super(settings);
        this.startHeight = startHeight;
        this.projectHeightmap = projectHeightmap;
    }

    @Override
    public Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        ChunkPos chunkPos = context.chunkPos();
        int x = chunkPos.getMinBlockX();
        int z = chunkPos.getMinBlockZ();
        Heightmap.Types type = this.projectHeightmap.orElse(Heightmap.Types.WORLD_SURFACE_WG);
        int y = context.chunkGenerator().getFirstOccupiedHeight(x, z, type, context.heightAccessor(), context.randomState());
        BlockPos start = new BlockPos(x, y, z);

        SchoolPiece piece = new SchoolPiece(context.structureTemplateManager(), TEMPLATE, start);
        return Optional.of(new GenerationStub(start, builder -> builder.addPiece(piece)));
    }

    @Override
    public StructureType<?> type() {
        return WorldgenReg.SCHOOL_TYPE.get();
    }
}
