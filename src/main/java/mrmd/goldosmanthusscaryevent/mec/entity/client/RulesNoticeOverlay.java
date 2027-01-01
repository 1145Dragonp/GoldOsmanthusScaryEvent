package mrmd.goldosmanthusscaryevent.mec.entity.client;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/**
 * 校规面板开关：收到告示包时切换 {@link RulesNoticeScreen}。
 * <p>
 * 真正的 Screen 会接管输入、锁定玩家操控；Esc / E 由 Screen 内部关闭。
 */
public final class RulesNoticeOverlay {

    private RulesNoticeOverlay() {
    }

    /** 收到告示包时切换开关。 */
    public static void toggle() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof RulesNoticeScreen) {
            mc.setScreen(null);
        } else {
            mc.setScreen(new RulesNoticeScreen(Component.translatable("gose.rule.title")));
        }
    }
}
