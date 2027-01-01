package mrmd.goldosmanthusscaryevent.mec.item;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * 手电筒物品。
 * <p>
 * 公共侧只负责状态（存 CUSTOM_DATA 组件）与交互：右键在 关闭 → 常亮 → 爆闪 → 关闭 间循环；
 * 所有光照计算与渲染句柄都在客户端 {@code mrmd.goldosmanthusscaryevent.hrd} 包下，通过 Veil 完成。
 */
public class HandLight extends Item {

    public static final String LIT_TAG = "gose:lit";
    public static final String STROBE_TAG = "gose:strobe";

    public HandLight(Properties properties) {
        super(properties);
    }

    private static CompoundTag readTag(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    }

    public static boolean isLit(ItemStack stack) {
        return readTag(stack).getBoolean(LIT_TAG);
    }

    public static boolean isStrobe(ItemStack stack) {
        return readTag(stack).getBoolean(STROBE_TAG);
    }

    private static void write(ItemStack stack, boolean lit, boolean strobe) {
        CompoundTag tag = readTag(stack);
        tag.putBoolean(LIT_TAG, lit);
        tag.putBoolean(STROBE_TAG, strobe);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean lit = isLit(stack);
        boolean strobe = isStrobe(stack);
        if (!lit) {
            write(stack, true, false);
        } else if (!strobe) {
            write(stack, true, true);
        } else {
            write(stack, false, false);
        }
        return InteractionResultHolder.success(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        String key = !isLit(stack) ? "item.gose.light.off"
                : isStrobe(stack) ? "item.gose.light.strobe"
                : "item.gose.light.on";
        tooltip.add(Component.translatable(key));
    }
}
