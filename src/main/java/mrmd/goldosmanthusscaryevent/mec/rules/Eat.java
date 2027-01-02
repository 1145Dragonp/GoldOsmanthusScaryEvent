package mrmd.goldosmanthusscaryevent.mec.rules;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;

import static mrmd.goldosmanthusscaryevent.MainClass.MODID;

/**
 * 禁止在学校吃东西：玩家吃完可食物品时扣分。仅在校内生效，重置前只扣一次。
 */
@EventBusSubscriber(modid = MODID)
public class Eat {

    /** 本规则标识。 */
    private static final String RULE_ID = "eat";
    /** 每次违规扣分数。 */
    private static final int SCORE_PENALTY = 1;

    @SubscribeEvent
    public static void onFinishUseItem(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        if (player.level().isClientSide()) {
            return;
        }
        if (!InSchoolD.isInSchool(player)) {
            return;
        }
        // 只认定可食用物品。
        if (event.getItem().get(DataComponents.FOOD) == null) {
            return;
        }
        PlayScore.deductOnce(player, SCORE_PENALTY, RULE_ID);
    }
}
