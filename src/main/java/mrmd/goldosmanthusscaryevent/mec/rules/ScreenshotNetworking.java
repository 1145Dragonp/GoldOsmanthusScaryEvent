package mrmd.goldosmanthusscaryevent.mec.rules;

import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * 截图规则包注册：客户端 → 服务端，服务端判在校内后按规则一次性扣分。
 */
public final class ScreenshotNetworking {

    /** 本规则标识。 */
    public static final String RULE_ID = "screenshot";
    /** 每次违规扣分数。 */
    private static final int SCORE_PENALTY = 1;

    private ScreenshotNetworking() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(
                ScreenshotPayload.TYPE,
                ScreenshotPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    Player player = context.player();
                    if (player.level().isClientSide()) {
                        return;
                    }
                    if (!InSchoolD.isInSchool(player)) {
                        return;
                    }
                    PlayScore.deductOnce(player, SCORE_PENALTY, RULE_ID);
                }));
    }
}
