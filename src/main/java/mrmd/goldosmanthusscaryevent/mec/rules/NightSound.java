package mrmd.goldosmanthusscaryevent.mec.rules;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ServerChatEvent;

import static mrmd.goldosmanthusscaryevent.MainClass.MODID;

/**
 * 夜间禁言规则：玩家在晚上于聊天框发送消息即扣分。仅在校内生效，重置前只扣一次。
 * <p>
 * 服务端聊天事件（{@link ServerChatEvent}）在服务端总线触发，斜杠指令不会进入本事件。
 */
@EventBusSubscriber(modid = MODID)
public class NightSound {

    /** 本规则标识。 */
    private static final String RULE_ID = "nightsound";
    /** 每次违规扣分数。 */
    private static final int SCORE_PENALTY = 1;

    /** 一天的 tick 数。 */
    private static final long DAY_TICKS = 24000L;
    /** 夜晚起始 tick（天黑）。 */
    private static final long NIGHT_START = 13000L;
    /** 夜晚结束 tick（天亮）。 */
    private static final long NIGHT_END = 23000L;

    @SubscribeEvent
    public static void onServerChat(ServerChatEvent event) {
        ServerPlayer player = event.getPlayer();
        if (player.level().isClientSide()) {
            return;
        }
        if (!InSchoolD.isInSchool(player)) {
            return;
        }
        long time = player.level().getDayTime() % DAY_TICKS;
        if (time < NIGHT_START || time >= NIGHT_END) {
            return;
        }
        PlayScore.deductOnce(player, SCORE_PENALTY, RULE_ID);
    }
}
