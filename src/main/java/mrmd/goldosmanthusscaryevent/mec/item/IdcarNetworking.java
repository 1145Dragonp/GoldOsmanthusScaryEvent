package mrmd.goldosmanthusscaryevent.mec.item;

import mrmd.goldosmanthusscaryevent.mec.item.client.IdcarOverlay;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * idcar 定位包注册：服务端 → 客户端，把学校坐标交给 HUD 显示。
 */
public final class IdcarNetworking {

    private IdcarNetworking() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(
                IdcarPayload.TYPE,
                IdcarPayload.STREAM_CODEC,
                (payload, context) -> {
                    if (FMLEnvironment.dist == Dist.CLIENT) {
                        context.enqueueWork(() ->
                                IdcarOverlay.onPayload(payload.show(), payload.x(), payload.z()));
                    }
                });
    }
}
