package mrmd.goldosmanthusscaryevent.mec.rules;

import mrmd.goldosmanthusscaryevent.mec.entity.kzxsmec.KzxEntity;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

import static mrmd.goldosmanthusscaryevent.MainClass.MODID;

/**
 * 禁止攻击孔子像：玩家作为攻击者命中 {@link KzxEntity} 并造成实际伤害时扣该玩家分。
 * <p>
 * 仅在校内生效，重置前只扣一次；判定依托 {@link InSchoolD#isInSchool()}。
 */
@EventBusSubscriber(modid = MODID)
public class BrokenKJ {

    /** 本规则标识。 */
    private static final String RULE_ID = "brokenkj";
    /** 每次违规扣分数。 */
    private static final int SCORE_PENALTY = 1;

    @SubscribeEvent
    public static void onLivingDamage(LivingDamageEvent.Post event) {
        // 受害者必须是孔子像。
        if (!(event.getEntity() instanceof KzxEntity)) {
            return;
        }
        DamageSource source = event.getSource();
        if (!(source.getEntity() instanceof Player attacker)) {
            return;
        }
        if (attacker.level().isClientSide()) {
            return;
        }
        if (!InSchoolD.isInSchool(attacker)) {
            return;
        }
        // 实际造成了伤害才计数。
        if (event.getNewDamage() <= 0.0F) {
            return;
        }
        PlayScore.deductOnce(attacker, SCORE_PENALTY, RULE_ID);
    }
}
