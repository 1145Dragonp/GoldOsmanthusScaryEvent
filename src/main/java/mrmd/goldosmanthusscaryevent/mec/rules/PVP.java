package mrmd.goldosmanthusscaryevent.mec.rules;

import mrmd.goldosmanthusscaryevent.mec.entity.kzxsmec.KzxEntity;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

import static mrmd.goldosmanthusscaryevent.MainClass.MODID;

/**
 * 禁止在学校 PVP / PVE：只要玩家作为攻击者造成了实际伤害，就扣该玩家分。
 * <p>
 * 打孔子像（{@link KzxEntity}）不算违规；本规则在重置前只扣一次。判定依托 {@link InSchoolD#isInSchool()}。
 */
@EventBusSubscriber(modid = MODID)
public class PVP {

    /** 本规则标识。 */
    private static final String RULE_ID = "pvp";
    /** 每次违规扣分数。 */
    private static final int SCORE_PENALTY = 1;

    @SubscribeEvent
    public static void onLivingDamage(LivingDamageEvent.Post event) {
        // 打孔子像不算违规。
        if (event.getEntity() instanceof KzxEntity) {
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
