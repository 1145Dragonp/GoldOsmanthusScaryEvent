package mrmd.goldosmanthusscaryevent.mec.entity.ruleslist;

import mrmd.goldosmanthusscaryevent.mec.entity.client.RulesNoticeOverlay;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * 校规告示包注册：服务端 → 客户端，收到后切换规则 HUD。
 */
public final class NoticeRulesNetworking {

    private NoticeRulesNetworking() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(
                NoticeRulesPayload.TYPE,
                NoticeRulesPayload.STREAM_CODEC,
                (payload, context) -> {
                    if (FMLEnvironment.dist == Dist.CLIENT) {
                        context.enqueueWork(RulesNoticeOverlay::toggle);
                    }
                });
    }
}
