package mrmd.goldosmanthusscaryevent.mec.noscore;

import mrmd.goldosmanthusscaryevent.mec.entity.tzrsmec.TzrEntity;
import mrmd.goldosmanthusscaryevent.mec.rules.InSchoolD;
import mrmd.goldosmanthusscaryevent.mec.rules.PlayScore;
import mrmd.goldosmanthusscaryevent.reg.Entity;
import mrmd.goldosmanthusscaryevent.reg.Itemreg;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static mrmd.goldosmanthusscaryevent.MainClass.MODID;

@EventBusSubscriber(modid = MODID)
public class oneday {

    private static final long DAY_TICKS = 24000L;
    private static final int COMMAND_DELAY_TICKS = 60;
    private static final int CUTSCENE_TICKS = 20;
    private static final double SPAWN_DIST = 2.0D;
    private static final int BLINDNESS_TICKS = 60;
    private static final int FREEZE_AMPLIFIER = 255;
    private static final long AFTERNOON_START = 6000L;
    private static final long AFTERNOON_END = 12000L;
    private static final String SCARED_KEY = "gose_day1_scared";
    /** 第 1 天演出完成所在自然日（getDayTime/24000），用于 day2 按 day1+1 递进。 */
    private static final String DAY1_DAY_KEY = "gose_day1_day";

    private static final Map<UUID, Cutscene> ACTIVE = new HashMap<>();

    private oneday() {
    }

    public static void schedule(ServerPlayer player) {
        if (ACTIVE.containsKey(player.getUUID())) {
            return;
        }
        if (player.getPersistentData().getBoolean(SCARED_KEY)) {
            return;
        }
        ACTIVE.put(player.getUUID(), new Cutscene(player, null, COMMAND_DELAY_TICKS, 0, false));
    }

    /** 重置：清除第 1 天已演出标记，允许再次跳脸（被主任击杀时调用）。 */
    public static void reset(Player player) {
        player.getPersistentData().remove(SCARED_KEY);
        player.getPersistentData().remove(DAY1_DAY_KEY);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        ACTIVE.entrySet().removeIf(entry -> tickCutscene(entry.getValue()));
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (canStart(player)) {
                ACTIVE.put(player.getUUID(),
                        new Cutscene(player, null, 0, CUTSCENE_TICKS, false));
            }
        }
    }

    private static boolean canStart(ServerPlayer player) {
        if (player.level().isClientSide()) {
            return false;
        }
        if (player.isCreative() || player.isSpectator()) {
            return false;
        }
        if (player.getPersistentData().getBoolean(SCARED_KEY)) {
            return false;
        }
        if (ACTIVE.containsKey(player.getUUID())) {
            return false;
        }
        if (PlayScore.getScore(player) != 0) {
            return false;
        }
        // 天数大于 1 即可触发，不再与扣分日 penaltyDay 比较（避免残留扣分日脱节卡死）。
        if (currentDay(player) <= 1) {
            return false;
        }
        if (!player.onGround()) {
            return false;
        }
        return inAfternoon(player);
    }

    private static int currentDay(ServerPlayer player) {
        return (int) (player.level().getDayTime() / DAY_TICKS);
    }

    private static boolean inAfternoon(ServerPlayer player) {
        long time = player.level().getDayTime() % DAY_TICKS;
        return time >= AFTERNOON_START && time <= AFTERNOON_END;
    }

    /** 调试：逐项输出自然触发各判定条件的实时状态，便于定位被哪一条挡住。 */
    public static String debugStatus(ServerPlayer player) {
        int penaltyDay = PlayScore.getPenaltyDay(player);
        int day = currentDay(player);
        long time = player.level().getDayTime() % DAY_TICKS;
        int score = PlayScore.getScore(player);
        boolean nextDayOk = day > 1;
        boolean scoreOk = score == 0;
        return "creative=" + player.isCreative()
                + " spectator=" + player.isSpectator()
                + " inSchool=" + InSchoolD.isInSchool(player)
                + " scared=" + player.getPersistentData().getBoolean(SCARED_KEY)
                + " active=" + ACTIVE.containsKey(player.getUUID())
                + " score=" + score
                + " scoreOk=" + scoreOk
                + " penaltyDay=" + penaltyDay
                + " currentDay=" + day
                + " nextDayOk=" + nextDayOk
                + " onGround=" + player.onGround()
                + " time=" + time
                + " afternoon=" + inAfternoon(player)
                + " => canStart=" + canStart(player);
    }

    private static boolean tickCutscene(Cutscene cut) {
        ServerPlayer player = cut.player;
        if (!player.isAlive() || player.level().isClientSide()) {
            cleanup(cut);
            return true;
        }
        if (!cut.started) {
            if (cut.delayTicks > 0) {
                cut.delayTicks--;
                return false;
            }
            beginCutscene(cut);
            return false;
        }
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 5, FREEZE_AMPLIFIER, false, false));
        Vec3 velocity = player.getDeltaMovement();
        player.setDeltaMovement(0.0D, velocity.y, 0.0D);
        facePlayer(cut.actor, player);
        cut.ticksLeft--;
        if (cut.ticksLeft <= 0) {
            finish(cut);
            return true;
        }
        return false;
    }

    private static void beginCutscene(Cutscene cut) {
        ServerPlayer player = cut.player;
        Level level = player.level();
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 5, FREEZE_AMPLIFIER, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, BLINDNESS_TICKS, 0));

        Vec3 look = player.getLookAngle();
        Vec3 forward = new Vec3(look.x, 0.0D, look.z).normalize();
        Vec3 pos = player.position().add(forward.scale(SPAWN_DIST));

        TzrEntity actor = Entity.tzr.get().create(level);
        if (actor == null) {
            return;
        }
        actor.moveTo(pos.x, pos.y, pos.z, 0.0F, 0.0F);
        actor.setNoAi(true);
        actor.setCutscene(true);
        actor.setPersistenceRequired();
        facePlayer(actor, player);
        level.addFreshEntity(actor);

        cut.actor = actor;
        cut.ticksLeft = CUTSCENE_TICKS;
        cut.started = true;
    }

    private static void finish(Cutscene cut) {
        if (cut.actor != null && cut.actor.isAlive()) {
            ItemStack stack = new ItemStack(Itemreg.LIGHT.get());
            ItemEntity light = new ItemEntity(cut.actor.level(),
                    cut.actor.getX(), cut.actor.getY(), cut.actor.getZ(), stack);
            cut.actor.level().addFreshEntity(light);
            cut.actor.discard();
        }
        cut.player.getPersistentData().putBoolean(SCARED_KEY, true);
        cut.player.getPersistentData().putInt(DAY1_DAY_KEY, currentDay(cut.player));
    }

    private static void cleanup(Cutscene cut) {
        if (cut.actor != null && cut.actor.isAlive()) {
            cut.actor.discard();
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

    private static final class Cutscene {
        private final ServerPlayer player;
        private TzrEntity actor;
        private int delayTicks;
        private int ticksLeft;
        private boolean started;

        private Cutscene(ServerPlayer player, TzrEntity actor, int delayTicks, int ticksLeft, boolean started) {
            this.player = player;
            this.actor = actor;
            this.delayTicks = delayTicks;
            this.ticksLeft = ticksLeft;
            this.started = started;
        }
    }
}
