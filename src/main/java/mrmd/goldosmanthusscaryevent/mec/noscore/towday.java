package mrmd.goldosmanthusscaryevent.mec.noscore;

import mrmd.goldosmanthusscaryevent.mec.entity.tzrsmec.TzrEntity;
import mrmd.goldosmanthusscaryevent.mec.entity.tzrsmec.TzrFlashPayload;
import mrmd.goldosmanthusscaryevent.reg.Entity;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static mrmd.goldosmanthusscaryevent.MainClass.MODID;

/**
 * 第 2 天惊吓：
 * <ul>
 *     <li>白天间歇在玩家视线附近闪现主任，短暂停留后随机消失，全程不攻击；</li>
 *     <li>玩家睡觉时在床前/床上对着玩家闪白屏 + 失明，随后强行唤醒；只触发一次，再睡不再受影响。</li>
 * </ul>
 * 阶段递进：必须先经历过第 1 天演出（{@code gose_day1_scared}）。
 */
@EventBusSubscriber(modid = MODID)
public class towday {

    private static final long DAY_TICKS = 24000L;
    /** 白天闪现窗口（tick）。 */
    private static final long DAY_START = 1000L;
    private static final long DAY_END = 11000L;
    /** 白天闪现：每 tick 触发概率为 1 / APPEAR_CHANCE。 */
    private static final int APPEAR_CHANCE = 100;
    /** 白天闪现停留时长（tick）：过一会自动消失。 */
    private static final int APPEAR_TICKS = 60;
    /** 白天闪现候选距离（格）：60 格以外远处，在玩家视角范围内。 */
    private static final double[] APPEAR_DISTS = {60.0D, 65.0D, 70.0D};
    /** 白天闪现水平偏航角（弧度），正前到左右采样。 */
    private static final double[] APPEAR_OFFSETS = {0.0D, -0.3D, 0.3D, -0.5D, 0.5D};
    /** 玩家靠近到该水平距离内，白天闪现立即消失（格）。 */
    private static final double VANISH_NEAR_DIST = 10.0D;
    /** 实体眼高估算（格），用于视线射线端点。 */
    private static final double EYE_HEIGHT = 1.62D;
    /** 睡觉惊吓在床前的距离（格）。 */
    private static final double SLEEP_SPAWN_DIST = 1.0D;
    private static final int BLINDNESS_TICKS = 60;
    /** 实体出现后延迟多少 tick 再闪白屏（先让主任站到面前）。 */
    private static final int FLASH_DELAY_TICKS = 10;
    /** 睡觉惊吓实体在玩家醒来后停留的 tick 数。 */
    private static final int SLEEP_ACTOR_TICKS = 30;

    private static final String DAY1_SCARED_KEY = "gose_day1_scared";
    private static final String SLEEP_SCARED_KEY = "gose_day2_sleep_scared";
    /** 第 1 天演出完成所在自然日，day2 只在 day1Day+1 当天出现。 */
    private static final String DAY1_DAY_KEY = "gose_day1_day";
    /** 第 2 天睡觉惊吓完成所在自然日，day3 只在 day2Day+1 当天出现。 */
    private static final String DAY2_DAY_KEY = "gose_day2_day";

    private static final Map<UUID, Apparition> ACTIVE = new HashMap<>();
    private static final Map<UUID, Boolean> WAS_SLEEPING = new HashMap<>();
    /** 本场白天闪现已刷出次数（调试用，定位是否反复触发）。 */
    private static final Map<UUID, Integer> APPEAR_COUNT = new HashMap<>();
    /** 指令武装：上床后才触发睡觉惊吓的玩家。 */
    private static final Set<UUID> ARMED = new HashSet<>();

    private towday() {
    }

    /** 重置：清除第 2 天睡觉惊吓标记、武装状态与残留演出，允许再次触发。 */
    public static void reset(Player player) {
        Apparition old = ACTIVE.remove(player.getUUID());
        if (old != null) {
            discard(old);
        }
        APPEAR_COUNT.remove(player.getUUID());
        player.getPersistentData().remove(SLEEP_SCARED_KEY);
        player.getPersistentData().remove(DAY2_DAY_KEY);
        ARMED.remove(player.getUUID());
    }

    /** 调试指令：武装睡觉惊吓，玩家上床后才触发；不写只触发一次的标记。 */
    public static void scheduleSleepScare(ServerPlayer player) {
        ARMED.add(player.getUUID());
    }

    /** 调试：立即尝试刷一次白天闪现，绕过门槛与概率。 */
    public static void spawnApparitionNow(ServerPlayer player) {
        spawnApparition(player);
    }

    /** 调试：分别打印白天闪现、睡觉惊吓两个功能的前置条件实时值与是否满足。 */
    public static String debugStatus(ServerPlayer player) {
        long time = player.level().getDayTime() % DAY_TICKS;
        boolean inWindow = time >= DAY_START && time <= DAY_END;
        boolean creative = player.isCreative();
        boolean spectator = player.isSpectator();
        boolean day1Scared = player.getPersistentData().getBoolean(DAY1_SCARED_KEY);
        boolean active = ACTIVE.containsKey(player.getUUID());
        boolean sleepScared = player.getPersistentData().getBoolean(SLEEP_SCARED_KEY);
        boolean armed = ARMED.contains(player.getUUID());
        CompoundTag data = player.getPersistentData();
        int day1Day = data.contains(DAY1_DAY_KEY) ? data.getInt(DAY1_DAY_KEY) : -1;
        int day = currentDay(player);
        boolean day2Ok = isDay2(player);
        int appearCount = APPEAR_COUNT.getOrDefault(player.getUUID(), 0);
        Vec3 spot = findVisibleApparitionPos(player);

        boolean appearOk = canAppear(player);
        boolean sleepOk = canSleepScare(player);

        return "[白天闪现] creative=" + creative + " spectator=" + spectator
                + " day1Scared=" + day1Scared + " active=" + active
                + " day1Day=" + day1Day + " currentDay=" + day + " day2Ok=" + day2Ok
                + " inWindow=" + inWindow + " time=" + time
                + " spotFound=" + (spot != null) + " appearCount=" + appearCount
                + " => 前提满足=" + appearOk
                + "  ||  [睡觉惊吓] creative=" + creative + " spectator=" + spectator
                + " day1Scared=" + day1Scared + " sleepScared=" + sleepScared
                + " armed=" + armed + " sleeping=" + player.isSleeping()
                + " => 前提满足=" + sleepOk;
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        ACTIVE.entrySet().removeIf(entry -> tickApparition(entry.getValue()));

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (canAppear(player) && player.getRandom().nextInt(APPEAR_CHANCE) == 0) {
                spawnApparition(player);
            }

            boolean sleeping = player.isSleeping();
            boolean was = WAS_SLEEPING.getOrDefault(player.getUUID(), false);
            boolean armed = ARMED.contains(player.getUUID());
            // 武装标记只在 day2 当天有效；跨天后残留的 ARMED 不再触发睡觉惊吓。
            if (sleeping && !was && isDay2(player) && (canSleepScare(player) || armed)) {
                ARMED.remove(player.getUUID());
                sleepScare(player, canSleepScare(player));
            }
            WAS_SLEEPING.put(player.getUUID(), sleeping);
        }
    }

    private static boolean canAppear(ServerPlayer player) {
        if (player.level().isClientSide() || player.isCreative() || player.isSpectator()) {
            return false;
        }
        if (!player.getPersistentData().getBoolean(DAY1_SCARED_KEY)) {
            return false;
        }
        // day2 睡觉惊吓已成功（打标记）后，白天闪现随之退场，不再补演。
        if (player.getPersistentData().getBoolean(SLEEP_SCARED_KEY)) {
            return false;
        }
        if (!isDay2(player)) {
            return false;
        }
        if (ACTIVE.containsKey(player.getUUID())) {
            return false;
        }
        long time = player.level().getDayTime() % DAY_TICKS;
        return time >= DAY_START && time <= DAY_END;
    }

    private static boolean canSleepScare(ServerPlayer player) {
        if (player.level().isClientSide() || player.isCreative() || player.isSpectator()) {
            return false;
        }
        if (!player.getPersistentData().getBoolean(DAY1_SCARED_KEY)) {
            return false;
        }
        if (!isDay2(player)) {
            return false;
        }
        return !player.getPersistentData().getBoolean(SLEEP_SCARED_KEY);
    }

    private static int currentDay(ServerPlayer player) {
        return (int) (player.level().getDayTime() / DAY_TICKS);
    }

    /**
     * day1 演出成功后，次日起一直处于 day2 阶段；day2 没打上标记就留在当天补演，
     * 不限制必须是 day1Day+1 当天。day1 未记录则不满足。
     */
    private static boolean isDay2(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        if (!data.contains(DAY1_DAY_KEY)) {
            return false;
        }
        int day1Day = data.getInt(DAY1_DAY_KEY);
        return day1Day >= 0 && currentDay(player) >= day1Day + 1;
    }

    private static void spawnApparition(ServerPlayer player) {
        Level level = player.level();
        Vec3 pos = findVisibleApparitionPos(player);
        if (pos == null) {
            // 周围找不到不被遮挡、视线可达的位置，本次不刷。
            return;
        }

        TzrEntity actor = Entity.tzr.get().create(level);
        if (actor == null) {
            return;
        }
        actor.moveTo(pos.x, pos.y, pos.z, 0.0F, 0.0F);
        actor.setNoAi(true);
        actor.setCutscene(true);
        actor.setStrobe(true);
        actor.setPersistenceRequired();
        facePlayer(actor, player);
        level.addFreshEntity(actor);

        APPEAR_COUNT.merge(player.getUUID(), 1, Integer::sum);
        ACTIVE.put(player.getUUID(), new Apparition(player, actor, APPEAR_TICKS, 0, false, true));
    }

    /**
     * 在玩家前方由近到远、正前到左右采样候选位置，挑第一个"不卡进方块、且玩家视线可达"的点。
     * 复杂地形（非超平坦）下避免刷在墙后或方块里；全部不可见时返回 null。
     */
    private static Vec3 findVisibleApparitionPos(ServerPlayer player) {
        Level level = player.level();
        Vec3 look = player.getLookAngle();
        double fx = look.x;
        double fz = look.z;
        double len = Math.sqrt(fx * fx + fz * fz);
        if (len > 0.0D) {
            fx /= len;
            fz /= len;
        }

        for (double dist : APPEAR_DISTS) {
            for (double off : APPEAR_OFFSETS) {
                double cos = Math.cos(off);
                double sin = Math.sin(off);
                double dx = fx * cos - fz * sin;
                double dz = fx * sin + fz * cos;
                double hx = player.position().x + dx * dist;
                double hz = player.position().z + dz * dist;
                Vec3 standing = resolveStandingPos(level, hx, hz, player.position().y);
                // 只有落地有支撑、不卡墙、且玩家视线（眼睛+胸口）都无遮挡，才算看得见。
                if (standing != null && hasLineOfSight(level, player, standing)) {
                    return standing;
                }
            }
        }
        return null;
    }

    /**
     * 在候选水平坐标处向下找可站立高度：脚下为固体、脚位与头位为空。
     * 向上 3 格到向下 6 格范围内搜索，找不到（悬空/埋坡）返回 null。
     */
    private static Vec3 resolveStandingPos(Level level, double x, double z, double refY) {
        int base = Mth.floor(refY);
        for (int dy = 3; dy >= -6; dy--) {
            BlockPos feet = BlockPos.containing(x, base + dy, z);
            BlockPos below = feet.below();
            BlockPos head = feet.above();
            boolean groundSolid = !level.getBlockState(below).getCollisionShape(level, below).isEmpty();
            boolean feetClear = level.getBlockState(feet).getCollisionShape(level, feet).isEmpty();
            boolean headClear = level.getBlockState(head).getCollisionShape(level, head).isEmpty();
            if (groundSolid && feetClear && headClear) {
                return new Vec3(x, feet.getY(), z);
            }
        }
        return null;
    }

    /** 从玩家眼睛到候选实体眼睛、胸口各做一次碰撞射线，两条都 MISS 才算看得见。 */
    private static boolean hasLineOfSight(Level level, ServerPlayer player, Vec3 cand) {
        Vec3 from = player.getEyePosition(1.0F);
        return clipMiss(level, from, cand.add(0.0D, EYE_HEIGHT, 0.0D), player)
                && clipMiss(level, from, cand.add(0.0D, 0.9D, 0.0D), player);
    }

    private static boolean clipMiss(Level level, Vec3 from, Vec3 to, Player player) {
        BlockHitResult hit = level.clip(new ClipContext(
                from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        return hit.getType() == HitResult.Type.MISS;
    }

    private static void sleepScare(ServerPlayer player, boolean mark) {
        Level level = player.level();
        Apparition old = ACTIVE.remove(player.getUUID());
        if (old != null) {
            discard(old);
        }
        Vec3 look = player.getLookAngle();
        Vec3 forward = new Vec3(look.x, 0.0D, look.z).normalize();
        Vec3 pos = player.position().add(forward.scale(SLEEP_SPAWN_DIST));

        TzrEntity actor = Entity.tzr.get().create(level);
        if (actor != null) {
            actor.moveTo(pos.x, pos.y, pos.z, 0.0F, 0.0F);
            actor.setNoAi(true);
            actor.setCutscene(true);
            actor.setPersistenceRequired();
            facePlayer(actor, player);
            level.addFreshEntity(actor);
            // 先让主任站到面前，延迟 FLASH_DELAY_TICKS 后再白屏 + 失明 + 强醒。
            ACTIVE.put(player.getUUID(),
                    new Apparition(player, actor, SLEEP_ACTOR_TICKS, FLASH_DELAY_TICKS, mark, false));
        }
    }

    /** 延迟到点后：白屏 + 失明，强行唤醒，并按需写只触发一次的标记。 */
    private static void flashAndWake(Apparition app) {
        ServerPlayer player = app.player;
        player.connection.send(TzrFlashPayload.INSTANCE);
        player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, BLINDNESS_TICKS, 0));
        player.stopSleeping();
        if (app.mark) {
            player.getPersistentData().putBoolean(SLEEP_SCARED_KEY, true);
            player.getPersistentData().putInt(DAY2_DAY_KEY, currentDay(player));
        }
    }

    private static boolean tickApparition(Apparition app) {
        ServerPlayer player = app.player;
        if (!player.isAlive() || player.level().isClientSide()) {
            discard(app);
            return true;
        }
        if (app.actor != null && app.actor.isAlive()) {
            facePlayer(app.actor, player);
            if (app.daytime) {
                Vec3 apos = app.actor.position();
                Vec3 ppos = player.position();
                double dx = ppos.x - apos.x;
                double dz = ppos.z - apos.z;
                if (Math.sqrt(dx * dx + dz * dz) < VANISH_NEAR_DIST) {
                    discard(app);
                    return true;
                }
            }
        }
        // 白屏只用于晚上睡觉惊吓；白天观望不闪玩家屏幕。
        if (app.flashDelay > 0) {
            app.flashDelay--;
        } else if (!app.flashed) {
            app.flashed = true;
            flashAndWake(app);
        }
        app.ticksLeft--;
        if (app.ticksLeft <= 0) {
            discard(app);
            return true;
        }
        return false;
    }

    private static void discard(Apparition app) {
        if (app.actor != null && app.actor.isAlive()) {
            app.actor.discard();
        }
    }

    private static void facePlayer(TzrEntity actor, ServerPlayer player) {
        double dx = player.getX() - actor.getX();
        double dz = player.getZ() - actor.getZ();
        float yRot = (float) (Mth.atan2(dz, dx) * 180.0D / Mth.PI) - 90.0F;
        actor.setYRot(yRot);
        actor.setXRot(0.0F);
        actor.yBodyRot = yRot;
        actor.yHeadRot = yRot;
        actor.yBodyRotO = yRot;
        actor.yHeadRotO = yRot;
    }

    private static final class Apparition {
        private final ServerPlayer player;
        private TzrEntity actor;
        private int ticksLeft;
        private int flashDelay;
        private final boolean mark;
        private boolean flashed;
        /** true=白天远处观望（走近或到时消失）；false=睡觉惊吓。 */
        private final boolean daytime;

        private Apparition(ServerPlayer player, TzrEntity actor, int ticksLeft, int flashDelay,
                           boolean mark, boolean daytime) {
            this.player = player;
            this.actor = actor;
            this.ticksLeft = ticksLeft;
            this.flashDelay = flashDelay;
            this.mark = mark;
            this.flashed = flashDelay <= 0;
            this.daytime = daytime;
        }
    }
}
