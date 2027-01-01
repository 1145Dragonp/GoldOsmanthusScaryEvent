package mrmd.goldosmanthusscaryevent.mec.entity.tzrsmec;

import mrmd.goldosmanthusscaryevent.mec.entity.client.TzrFlashOverlay;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * 主任闪光包注册：服务端 → 客户端，收到后拉起客户端白屏覆盖层。
 */
public final class TzrFlashNetworking {

    private TzrFlashNetworking() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(
                TzrFlashPayload.TYPE,
                TzrFlashPayload.STREAM_CODEC,
                (payload, context) -> {
                    if (FMLEnvironment.dist == Dist.CLIENT) {
                        context.enqueueWork(TzrFlashOverlay::onFlash);
                    }
                });
    }
}
