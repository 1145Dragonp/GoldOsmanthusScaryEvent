package mrmd.goldosmanthusscaryevent.mec.rules;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenshotEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import static mrmd.goldosmanthusscaryevent.MainClass.MODID;

/**
 * 拍照规则：玩家完成一次游戏内截图时（{@link ScreenshotEvent}）向服务端发包，
 * 由 {@link ScreenshotNetworking} 判定在校内后按规则一次性扣分。
 * <p>
 * 注意：不能监听 {@code InputEvent.Key}——原版键盘处理在截图键分支直接 return，
 * 原始按键事件不会分发到总线，只能走截图事件。
 */
@EventBusSubscriber(modid = MODID, value = Dist.CLIENT)
public class F2 {

    private F2() {
    }

    @SubscribeEvent
    public static void onScreenshot(ScreenshotEvent event) {
        PacketDistributor.sendToServer(ScreenshotPayload.INSTANCE);
    }
}
