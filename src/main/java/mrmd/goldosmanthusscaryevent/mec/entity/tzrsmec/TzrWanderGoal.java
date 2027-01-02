package mrmd.goldosmanthusscaryevent.mec.entity.tzrsmec;

import net.minecraft.world.entity.ai.goal.RandomStrollGoal;

/**
 * 主任随机游荡 goal：普通主任保留闲逛；day3 追杀主任（hunter）禁用随机游荡，
 * 避免导航被墙/树卡住、近战 goal 停摆后接管走位而原地乱转。
 */
public class TzrWanderGoal extends RandomStrollGoal {

    private final TzrEntity mob;

    public TzrWanderGoal(TzrEntity mob, double speedModifier) {
        super(mob, speedModifier);
        this.mob = mob;
    }

    @Override
    public boolean canUse() {
        if (this.mob.isHunter()) {
            return false;
        }
        return super.canUse();
    }
}
