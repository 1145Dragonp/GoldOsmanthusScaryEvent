package mrmd.goldosmanthusscaryevent.mec.entity.tzrsmec;

import mrmd.goldosmanthusscaryevent.MainClass;
import mrmd.goldosmanthusscaryevent.reg.Entity;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.BlockPos;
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
    /** 手电是否持续爆闪（白天观望主任用），同步到客户端控制光源节拍。 */
    private static final EntityDataAccessor<Boolean> STROBE =
            SynchedEntityData.defineId(TzrEntity.class, EntityDataSerializers.BOOLEAN);
    /** day3 追杀主任：隔墙定位 + 卡住/掉坑/玩家躲屋时瞬移逼近，同步到客户端。 */
    private static final EntityDataAccessor<Boolean> HUNTER =
            SynchedEntityData.defineId(TzrEntity.class, EntityDataSerializers.BOOLEAN);

    /** 追杀主任：超过此距离（格）或丢失视线才考虑瞬移逼近。 */
    private static final double HUNTER_TELEPORT_DIST = 8.0D;
    /** 追杀主任：单次瞬移水平推进格数（每次只朝玩家挪 4 格，分多次逼近，不直接贴脸）。 */
    private static final double HUNTER_TELEPORT_STEP = 4.0D;
    /** 追杀主任：允许瞬移跨越的垂直落差上限（格）；超过此高低差不硬拉。 */
    private static final double HUNTER_TELEPORT_MAX_VERTICAL = 48.0D;
    /** 落点垂直搜索范围（格），以玩家高度为基准向下覆盖这么多格找站立位。 */
    private static final int HUNTER_TELEPORT_VERTICAL_RANGE = 48;
    /** 导航卡住连续 tick 数阈值：超过才判定没路、允许瞬移，避免一上来就飞。 */
    private static final int HUNTER_STUCK_TICKS = 20;
    /** 追杀主任：两次瞬移之间的冷却 tick 数。 */
    private static final int HUNTER_TELEPORT_COOLDOWN = 40;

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
    /** 演出标记：开场 jumpscare 用的主任不带攻击 AI，也不造成任何伤害。 */
    private boolean cutscene;
    /** 追杀主任瞬移冷却剩余 tick。 */
    private int teleportCooldown;
    /** 追杀主任导航卡住连续 tick 数：超过阈值才判定“没路”，才允许瞬移兜底。 */
    private int stuckTicks;
    /** 停滞采样参考位置（X/Z），用于判断导航在跑但实体原地没推进。 */
    private double stuckRefX;
    private double stuckRefZ;
    /** 停滞采样间隔计数（tick）。 */
    private int stuckSampleTicks;

    public TzrEntity(EntityType<? extends TzrEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        // 目标平地约 10 格/秒（0.5 格/tick）；地面摩擦与寻路转向会折损，实测偏慢时先加大此值。
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 100.0D)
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
        builder.define(STROBE, false);
        builder.define(HUNTER, false);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.5D, true));
        this.goalSelector.addGoal(2, new TzrWanderGoal(this, 1.0D));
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
            if (this.isHunter()) {
                keepHunterChasing();
                tryHunterTeleport();
            }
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
     * 预留：主任自身是否带特殊定位标记（NBT/状态位）。day3 追杀主任置位后目标 goal 可无视视线、
     * 隔墙直接定位玩家。
     */
    public boolean hasSpecialLocatorTag() {
        return this.entityData.get(HUNTER);
    }

    /** 演出期间置为 true：该主任不参与攻击、不造成伤害（开场 jumpscare 用）。 */
    public void setCutscene(boolean cutscene) {
        this.cutscene = cutscene;
    }

    public boolean isCutscene() {
        return this.cutscene;
    }

    /** 手电持续爆闪标志（同步客户端）：白天观望主任开启，光源按 7Hz 节拍亮灭。 */
    public void setStrobe(boolean strobe) {
        this.entityData.set(STROBE, strobe);
    }

    public boolean isStrobe() {
        return this.entityData.get(STROBE);
    }

    /** day3 追杀主任：隔墙定位 + 卡住/掉坑/玩家躲屋时瞬移逼近。 */
    public void setHunter(boolean hunter) {
        this.entityData.set(HUNTER, hunter);
    }

    public boolean isHunter() {
        return this.entityData.get(HUNTER);
    }

    /**
     * 追杀主任持续追击兜底：先持续朝玩家喂导航让它走路靠近；导航不在走、或导航在跑但原地没推进，
     * 都累计卡住 tick，超过阈值后由瞬移兜底接管。无重力悬停期间脚下踩到固体即恢复重力。
     */
    private void keepHunterChasing() {
        if (!(this.getTarget() instanceof ServerPlayer target) || !target.isAlive()) {
            this.stuckTicks = 0;
            return;
        }
        if (this.isNoGravity()) {
            BlockPos below = this.blockPosition().below();
            if (!this.level().getBlockState(below).getCollisionShape(this.level(), below).isEmpty()) {
                this.setNoGravity(false);
            }
        }
        boolean progressing;
        if (this.getNavigation().isInProgress()) {
            // 导航挂着路径不代表在推进：柱子下面会挂一条爬不上去的失败路径，按位移采样判断是否真在走。
            if (this.stuckSampleTicks++ >= 10) {
                double movedSqr = this.distanceToSqr(this.stuckRefX, this.getY(), this.stuckRefZ);
                this.stuckSampleTicks = 0;
                this.stuckRefX = this.getX();
                this.stuckRefZ = this.getZ();
                progressing = movedSqr > 0.04D; // 10 tick 内位移超过约 0.2 格才算在推进
            } else {
                progressing = true;
            }
        } else {
            this.getNavigation().moveTo(target, 1.4D);
            progressing = false;
        }
        if (progressing) {
            this.stuckTicks = 0;
        } else {
            this.stuckTicks += this.getNavigation().isInProgress() ? 10 : 1;
        }
    }

    /**
     * 追杀主任逼近：先走路靠近；导航卡住超时、隔墙看不见、或水平距离过远时才瞬移兜底。
     * 单次水平只朝玩家推 4 格、分多次逼近；垂直落差容忍 48 格。鞘翅滑翔玩家不传送。
     */
    private void tryHunterTeleport() {
        if (!(this.getTarget() instanceof ServerPlayer target) || !target.isAlive()) {
            return;
        }
        // 鞘翅滑翔中的玩家不直接传送，避免把主任拽到空中。
        if (target.isFallFlying()) {
            return;
        }
        if (this.teleportCooldown > 0) {
            this.teleportCooldown--;
            return;
        }
        double dist = this.distanceTo(target);
        double gap = target.getY() - this.getY();
        boolean blocked = !this.hasLineOfSight(target);
        boolean stuck = this.stuckTicks >= HUNTER_STUCK_TICKS;
        // 有视线、没卡住、贴近：靠导航步行，不触发瞬移。
        if (!blocked && !stuck && dist <= HUNTER_TELEPORT_DIST) {
            return;
        }
        // 高低差超过容忍上限，不一次性硬拉上去。
        if (gap > HUNTER_TELEPORT_MAX_VERTICAL) {
            return;
        }
        Vec3 tp = computeHunterTeleport(target);
        if (tp == null) {
            this.teleportCooldown = HUNTER_TELEPORT_COOLDOWN;
            return;
        }
        this.moveTo(tp.x, tp.y, tp.z, this.getYRot(), this.getXRot());
        // 清掉瞬移前残留的寻路路径，避免旧路径继续拉扯实体方向。
        this.getNavigation().stop();
        this.teleportCooldown = HUNTER_TELEPORT_COOLDOWN;
    }

    /**
     * 落点：卡住（隔墙/高处/超距）触发瞬移时，围绕玩家四周 ±1.5/±2.5 格多候选找站立位，
     * 落点：从猎人当前位置朝玩家方向水平推进 4 格（沿线 2.5/3/3.5/4 格、左右 ±1 格微调），
     * 高度对齐玩家所在层；先找脚下有支撑的站立位，再找悬空位，都找不到才贴到玩家身边并关闭重力悬停。
     */
    private Vec3 computeHunterTeleport(ServerPlayer target) {
        Level level = this.level();
        double dx = target.getX() - this.getX();
        double dz = target.getZ() - this.getZ();
        double len = Math.sqrt(dx * dx + dz * dz);
        double ux;
        double uz;
        if (len < 1.0E-4D) {
            ux = 0.0D;
            uz = 0.0D;
        } else {
            ux = dx / len;
            uz = dz / len;
        }
        // 水平垂直方向，用于左右微调落点。
        double px = -uz;
        double pz = ux;
        double[][] cand = {
                {ux * HUNTER_TELEPORT_STEP, uz * HUNTER_TELEPORT_STEP},
                {ux * 3.5D, uz * 3.5D},
                {ux * 3.0D, uz * 3.0D},
                {ux * 2.5D, uz * 2.5D},
                {ux * HUNTER_TELEPORT_STEP + px, uz * HUNTER_TELEPORT_STEP + pz},
                {ux * HUNTER_TELEPORT_STEP - px, uz * HUNTER_TELEPORT_STEP - pz},
                {ux * 3.0D + px, uz * 3.0D + pz},
                {ux * 3.0D - px, uz * 3.0D - pz}
        };
        double ox = this.getX();
        double oz = this.getZ();
        // 1. 脚下有固体支撑的站立位，恢复重力。
        for (double[] c : cand) {
            Vec3 stand = findStanding(level, ox + c[0], oz + c[1], target.getY(), true);
            if (stand != null) {
                this.setNoGravity(false);
                return stand;
            }
        }
        // 2. 脚空、头空的悬空位，仍保留重力，落地后自己下落到最近地面。
        for (double[] c : cand) {
            Vec3 stand = findStanding(level, ox + c[0], oz + c[1], target.getY(), false);
            if (stand != null) {
                this.setNoGravity(false);
                return stand;
            }
        }
        // 3. 强制兜底：没有任何落脚点，直接贴到玩家身边，关闭重力悬停，不再校验方块。
        this.setNoGravity(true);
        return new Vec3(target.getX(), target.getY(), target.getZ());
    }

    /** 在指定 x,z、以 baseY 为基准向上 3 格、向下覆盖 48 格找站立位；requireSupport 为 true 时脚下必须有固体。 */
    private Vec3 findStanding(Level level, double x, double z, double baseY, boolean requireSupport) {
        for (int dy = 3; dy >= 3 - HUNTER_TELEPORT_VERTICAL_RANGE; dy--) {
            double y = baseY + dy;
            BlockPos footPos = BlockPos.containing(x, y, z);
            BlockPos headPos = footPos.above();
            boolean footFree = level.getBlockState(footPos).getCollisionShape(level, footPos).isEmpty();
            boolean headFree = level.getBlockState(headPos).getCollisionShape(level, headPos).isEmpty();
            if (!footFree || !headFree) {
                continue;
            }
            if (requireSupport) {
                boolean solidBelow = !level.getBlockState(footPos.below()).getCollisionShape(level, footPos.below()).isEmpty();
                if (!solidBelow) {
                    continue;
                }
            }
            return new Vec3(x, y, z);
        }
        return null;
    }

    @Override
    public boolean doHurtTarget(net.minecraft.world.entity.Entity target) {
        if (this.cutscene) {
            return false;
        }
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
