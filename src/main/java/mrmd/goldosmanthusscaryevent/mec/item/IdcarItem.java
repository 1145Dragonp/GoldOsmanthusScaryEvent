package mrmd.goldosmanthusscaryevent.mec.item;

import com.mojang.datafixers.util.Pair;
import mrmd.goldosmanthusscaryevent.MainClass;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.Structure;

import java.util.List;

/**
 * 定位物品 idcar：右键在「显示 / 隐藏」最近学校结构坐标间切换。
 * <p>显隐状态存在物品 CUSTOM_DATA；坐标由服务端查询最近 {@code gose:school} 结构后经网络包下发，
 * 客户端在快捷栏上方显示。
 */
public class IdcarItem extends Item {

    private static final ResourceLocation SCHOOL_ID =
            ResourceLocation.fromNamespaceAndPath(MainClass.MODID, "school");
    /** 结构检索半径（区块，1 区块 = 16 格）。 */
    private static final int SEARCH_RADIUS = 100;
    private static final String SHOW_TAG = "gose:show";

    public IdcarItem(Properties properties) {
        super(properties);
    }

    private static CompoundTag readTag(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    }

    public static boolean isShow(ItemStack stack) {
        return readTag(stack).getBoolean(SHOW_TAG);
    }

    private static void write(ItemStack stack, boolean show) {
        CompoundTag tag = readTag(stack);
        tag.putBoolean(SHOW_TAG, show);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean show = !isShow(stack);
        write(stack, show);

        if (!level.isClientSide() && player instanceof ServerPlayer sp) {
            if (show) {
                BlockPos pos = findNearestSchool(sp);
                if (pos != null) {
                    sp.connection.send(new IdcarPayload(true, pos.getX(), pos.getZ()));
                } else {
                    sp.connection.send(new IdcarPayload(false, 0, 0));
                }
            } else {
                sp.connection.send(new IdcarPayload(false, 0, 0));
            }
        }
        return InteractionResultHolder.success(stack);
    }

    /** 查询玩家周围最近的学校结构起始坐标；找不到返回 null。 */
    private static BlockPos findNearestSchool(ServerPlayer player) {
        ServerLevel level = (ServerLevel) player.level();
        Holder.Reference<Structure> holder = level.registryAccess()
                .registryOrThrow(Registries.STRUCTURE).getHolder(SCHOOL_ID).orElse(null);
        if (holder == null) {
            return null;
        }
        HolderSet<Structure> holderSet = HolderSet.direct(holder);
        Pair<BlockPos, Holder<Structure>> pair = level.getChunkSource().getGenerator()
                .findNearestMapStructure(level, holderSet, player.blockPosition(), SEARCH_RADIUS, false);
        return pair == null ? null : pair.getFirst();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(isShow(stack) ? "item.gose.idcar.on" : "item.gose.idcar.off"));
        tooltip.add(Component.translatable("item.gose.idcar.tips"));
    }
}
