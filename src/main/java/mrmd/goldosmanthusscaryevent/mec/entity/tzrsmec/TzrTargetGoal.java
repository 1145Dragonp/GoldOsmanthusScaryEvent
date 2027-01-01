package mrmd.goldosmanthusscaryevent.mec.entity.tzrsmec;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

import java.util.List;

/**
 * 主任搜敌目标 goal：
 * <ul>
 *   <li>主任自身带有特殊定位标记（预留 NBT/状态位，见 {@link TzrEntity#hasSpecialLocatorTag()}）时，
 *       可无视视线、隔墙直接定位玩家；</li>
 *   <li>没有该标记时必须视线可见，隔墙、背对不锁定。</li>
 * </ul>
 * 锁定后只要目标仍存活且在 FOLLOW_RANGE 内就不丢，避免追着跑时短暂脱离视线而中断追击、转头闲逛。
 */
public class TzrTargetGoal extends TargetGoal {
    private final TzrEntity mob;

    public TzrTargetGoal(TzrEntity mob) {
        super(mob, false, false);
        this.mob = mob;
    }

    private double followRange() {
        return this.mob.getAttributeValue(Attributes.FOLLOW_RANGE);
    }

    @Override
    public boolean canUse() {
        double range = this.followRange();
        AABB searchBox = this.mob.getBoundingBox().inflate(range, 4.0D, range);
        List<Player> players = this.mob.level().getEntitiesOfClass(Player.class, searchBox, this::canTarget);
        Player nearest = null;
        double bestSqr = Double.MAX_VALUE;
        for (Player player : players) {
            double distSqr = this.mob.distanceToSqr(player);
            if (distSqr < bestSqr) {
                bestSqr = distSqr;
                nearest = player;
            }
        }
        if (nearest == null) {
            return false;
        }
        this.mob.setTarget(nearest);
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        LivingEntity target = this.mob.getTarget();
        if (target == null || !target.isAlive()) {
            return false;
        }
        // 主任带特殊定位标记时隔墙持续追踪；否则目标脱离视线后丢失。
        if (!this.mob.hasSpecialLocatorTag() && !this.mob.getSensing().hasLineOfSight(target)) {
            return false;
        }
        double range = this.followRange();
        return this.mob.distanceToSqr(target) <= range * range;
    }

    /** 判断一个玩家是否可被主任锁定：排除创造/旁观；主任带定位标记时绕过视线，否则必须可见。 */
    private boolean canTarget(Player player) {
        if (player.isCreative() || player.isSpectator()) {
            return false;
        }
        if (this.mob.hasSpecialLocatorTag()) {
            return true;
        }
        return this.mob.getSensing().hasLineOfSight(player);
    }
}
