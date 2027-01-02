package mrmd.goldosmanthusscaryevent.mec.item.client;

import mrmd.goldosmanthusscaryevent.MainClass;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

/**
 * idcar 坐标 HUD：在快捷栏上方显示最近学校结构的 X/Z 坐标，由服务端包控制显隐。
 */
@EventBusSubscriber(modid = MainClass.MODID, value = Dist.CLIENT)
public final class IdcarOverlay {

    private static boolean show;
    private static int x;
    private static int z;

    private IdcarOverlay() {
    }

    /** 收到定位包：记录显隐与坐标。 */
    public static void onPayload(boolean visible, int posX, int posZ) {
        show = visible;
        x = posX;
        z = posZ;
    }

    @SubscribeEvent
    static void onRenderGui(RenderGuiEvent.Post event) {
        if (!show) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            return;
        }
        Component text = Component.translatable("item.gose.idcar.coord", x, z);
        int screenWidth = mc.getWindow().getGuiScaledWidth();
        // 快捷栏上方一点：快捷栏贴底，其上抬约 26 像素。
        int screenHeight = mc.getWindow().getGuiScaledHeight();
        int textY = screenHeight - 56;
        event.getGuiGraphics().drawCenteredString(mc.font, text, screenWidth / 2, textY, 0xFFFFFF);
    }
}
