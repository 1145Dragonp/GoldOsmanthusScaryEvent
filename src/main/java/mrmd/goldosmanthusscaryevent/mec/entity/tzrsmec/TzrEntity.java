package mrmd.goldosmanthusscaryevent.mec.entity.tzrsmec;

import mrmd.goldosmanthusscaryevent.MainClass;
import mrmd.goldosmanthusscaryevent.reg.Entity;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public class TzrEntity extends PathfinderMob implements GeoEntity {
    private static final RawAnimation RUN = RawAnimation.begin().thenLoop("run");
    private static final RawAnimation WEAK = RawAnimation.begin().thenLoop("weak");
    private static final RawAnimation ATTACK = RawAnimation.begin().thenPlay("daman");

    private static final EntityDataAccessor<Boolean> ATTACKING =
            SynchedEntityData.defineId(TzrEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> CHASING =
            SynchedEntityData.defineId(TzrEntity.class, EntityDataSerializers.BOOLEAN);

    /** 主任专属伤害类型：死亡消息走 death.attack.gose_tzr。 */
    public static final ResourceKey<DamageType> TZR_DAMAGE = ResourceKey.create(
            Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath(MainClass.MODID, "tzr"));

    /** 触发手电爆闪的最小距离（格），近战范围内不闪。 */
    private static final double MIN_FLASH_DIST = 5.0D;
    /** 触发手电爆闪的最大距离（格）。 */
    private static final double MAX_FLASH_DIST = 16.0D;
    /** 黑暗效果持续 tick 数（5 秒 = 100 tick）。 */
    private static final int DARKNESS_TICKS = 100;
    /** 白屏开始后多久施加黑暗（1 秒 = 20 tick），黑暗与剩余白屏叠加。 */
    private static final int DARKNESS_DELAY_TICKS = 20;
    /** 闪光视野半角的余弦值（cos 60°）：视线与玩家方向夹角小于 60° 才算面对。 */
    private static final double FLASH_FOV_COS = 0.5D;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int attackAnimTimer;
    /** 当前目标是否已经被闪白屏过（阶段式：只闪一次，闪完继续近战）。 */
    private boolean flashed;
    /** 上一次锁定的目标，目标切换时重置闪光标记。 */
    private LivingEntity lastTarget;
    /** 黑暗效果延迟施加 tick 数：白屏播完再上黑暗。 */
    private int darknessDelay;

    public TzrEntity(EntityType<? extends TzrEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        // 目标平地约 10 格/秒（0.5 格/tick）；地面摩擦与寻路转向会折损，实测偏慢时先加大此值。
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.5D)
                .add(Attributes.ATTACK_DAMAGE, 1145.0D)
                .add(Attributes.FOLLOW_RANGE, 100.0D);
    }

    public static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(Entity.tzr.get(), createAttributes().build());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ATTACKING, false);
        builder.define(CHASING, false);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.5D, true));
        this.goalSelector.addGoal(2, new RandomStrollGoal(this, 1.0D));
        this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 8.0F));
        // 不要求视线可见，100 格内隔墙也能定位创造/旁观以外的玩家。
        this.targetSelector.addGoal(1, new TzrTargetGoal(this));
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide) {
            this.entityData.set(CHASING, this.getTarget() != null);
            tryFlashAtPlayer();
        }
        if (this.attackAnimTimer > 0) {
            this.attackAnimTimer--;
            if (this.attackAnimTimer <= 0) {
                this.entityData.set(ATTACKING, false);
            }
        }
    }

    /**
     * 阶段式闪光：主任正对玩家、且视线未被遮挡时，在中距离朝玩家闪一次白屏；
     * 白屏开始 1 秒后再附加黑暗。闪完继续靠近近战，不再循环反复闪。
     * 目标丢失或切换后才允许重新闪光；创造/旁观玩家不受影响。
     */
    private void tryFlashAtPlayer() {
        LivingEntity target = this.getTarget();
        if (!(target instanceof ServerPlayer sp) || sp.isCreative() || sp.isSpectator()) {
            this.flashed = false;
            this.lastTarget = null;
            this.darknessDelay = 0;
            return;
        }
        if (target != this.lastTarget) {
            this.lastTarget = target;
            this.flashed = false;
            this.darknessDelay = 0;
        }

        // 白屏开始 1 秒后施加黑暗；延迟归零对当前目标上黑暗。
        if (this.darknessDelay > 0) {
            this.darknessDelay--;
            if (this.darknessDelay == 0) {
                sp.addEffect(new MobEffectInstance(MobEffects.DARKNESS, DARKNESS_TICKS, 0));
            }
            return;
        }
        if (this.flashed) {
            return;
        }

        double distance = this.distanceTo(sp);
        if (distance < MIN_FLASH_DIST || distance > MAX_FLASH_DIST) {
            return;
        }
        // 手电光沿直线传播：必须主任视线正对玩家（夹角 < 60°），且中间没有墙遮挡。
        Vec3 eye = this.getEyePosition(1.0F);
        Vec3 toEye = sp.getEyePosition(1.0F).subtract(eye).normalize();
        if (this.getLookAngle().dot(toEye) < FLASH_FOV_COS) {
            return;
        }
        if (!this.hasLineOfSight(sp)) {
            return;
        }

        sp.connection.send(TzrFlashPayload.INSTANCE);
        this.flashed = true;
        this.darknessDelay = DARKNESS_DELAY_TICKS;
    }

    /** 客户端判断主任是否处于追击状态（追击常亮手电，游荡才爆闪）。 */
    public boolean isChasing() {
        return this.entityData.get(CHASING);
    }

    /**
     * 预留：主任自身是否带特殊定位标记（NBT/状态位）。带标记时目标 goal 可无视视线、
     * 隔墙直接定位玩家；当前一律返回 false。后续在这里接上 NBT 或同步数据位的判断即可。
     */
    public boolean hasSpecialLocatorTag() {
        return false;
    }

    @Override
    public boolean doHurtTarget(net.minecraft.world.entity.Entity target) {
        float damage = (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE);
        DamageSource source = this.damageSources().source(TZR_DAMAGE, this, this);
        boolean hurt = target.hurt(source, damage);
        if (hurt) {
            float knockback = this.getKnockback(target, source);
            if (knockback > 0.0F && target instanceof LivingEntity living) {
                living.knockback(
                        knockback * 0.5F,
                        (double) Mth.sin(this.getYRot() * (float) Math.PI / 180.0F),
                        (double) (-Mth.cos(this.getYRot() * (float) Math.PI / 180.0F))
                );
                this.setDeltaMovement(this.getDeltaMovement().multiply(0.6, 1.0, 0.6));
            }
            this.setLastHurtMob(target);
            this.playAttackSound();
            this.attackAnimTimer = 7;
            this.entityData.set(ATTACKING, true);
        }
        return hurt;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        // 基础控制器：腿与身体的跑/游荡动画，攻击时不打断，保证边跑边打。
        controllers.add(new AnimationController<>(this, "body", 0, state -> {
            if (!state.isMoving()) {
                return PlayState.STOP;
            }
            if (this.entityData.get(CHASING)) {
                // 追击跑步动画提速，配合更快的移动速度。
                state.setControllerSpeed(3F);
                return state.setAndContinue(RUN);
            }
            state.setControllerSpeed(1.0F);
            return state.setAndContinue(WEAK);
        }));
        // 攻击控制器：单独叠加左臂挥击动画，与基础跑步动画并存，不冻结腿部动作。
        controllers.add(new AnimationController<>(this, "attack", 0, state -> {
            if (this.entityData.get(ATTACKING)) {
                return state.setAndContinue(ATTACK);
            }
            return PlayState.STOP;
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
