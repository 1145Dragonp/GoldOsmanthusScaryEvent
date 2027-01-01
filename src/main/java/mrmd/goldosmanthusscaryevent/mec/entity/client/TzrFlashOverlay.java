package mrmd.goldosmanthusscaryevent.mec.entity.client;

import mrmd.goldosmanthusscaryevent.MainClass;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

/**
 * 主任手电爆闪白屏覆盖层：收到闪光包后全屏纯白淡入淡出。
 * <p>
 * 黑暗效果由服务端施加，这里只负责白屏那一瞬的视觉。
 */
@EventBusSubscriber(modid = MainClass.MODID, value = Dist.CLIENT)
public final class TzrFlashOverlay {

    /** 白屏持续 tick 数（3 秒 = 60 tick）。 */
    private static final int FLASH_DURATION = 60;
    /** 其中保持纯白的 tick 数，剩余时间线性淡出。 */
    private static final int SOLID_TICKS = 40;

    private static int flashTicks = 0;

    private TzrFlashOverlay() {
    }

    /** 收到闪光包时调用：重新拉起白屏。 */
    public static void onFlash() {
        flashTicks = FLASH_DURATION;
    }

    @SubscribeEvent
    static void onClientTick(ClientTickEvent.Post event) {
        if (flashTicks > 0) {
            flashTicks--;
        }
    }

    @SubscribeEvent
    static void onRenderGui(RenderGuiEvent.Post event) {
        if (flashTicks <= 0) {
            return;
        }
        int alpha;
        if (flashTicks > SOLID_TICKS) {
            alpha = 255;
        } else {
            alpha = (int) (255.0F * flashTicks / SOLID_TICKS);
        }
        Minecraft mc = Minecraft.getInstance();
        int color = (alpha << 24) | 0xFFFFFF;
        event.getGuiGraphics().fill(0, 0, mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight(), color);
    }
}
