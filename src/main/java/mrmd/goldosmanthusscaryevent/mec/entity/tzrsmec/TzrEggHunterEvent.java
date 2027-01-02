package mrmd.goldosmanthusscaryevent.mec.entity.tzrsmec;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

import static mrmd.goldosmanthusscaryevent.MainClass.MODID;

/**
 * 生成蛋刷出的主任直接作为最终追杀形态（hunter）：隔墙定位、瞬移逼近、可攻击。
 * 剧情演出实体（cutscene）与已显式标记 hunter 的实体不处理。
 */
@EventBusSubscriber(modid = MODID)
public class TzrEggHunterEvent {

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (!(event.getEntity() instanceof TzrEntity tzr)) {
            return;
        }
        if (tzr.isCutscene() || tzr.isHunter()) {
            return;
        }
        tzr.setHunter(true);
    }
}
