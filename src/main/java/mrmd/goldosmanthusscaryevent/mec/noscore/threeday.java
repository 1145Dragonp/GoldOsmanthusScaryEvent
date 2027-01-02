package mrmd.goldosmanthusscaryevent.mec.noscore;

import mrmd.goldosmanthusscaryevent.mec.entity.tzrsmec.TzrEntity;
import mrmd.goldosmanthusscaryevent.reg.Entity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static mrmd.goldosmanthusscaryevent.MainClass.MODID;

/**
 * 第 3 天结局：白天突脸掉落「处决通知书」成书，夜里主任出现在玩家 60 格外追杀——
 * 隔墙定位，卡住/掉坑/玩家躲屋时瞬移 4 格逼近，追杀到玩家死亡或天亮。
 * 递进前提：仅 day2 睡觉惊吓已演出（day2Day+1 当天）。
 */
@EventBusSubscriber(modid = MODID)
public class threeday {

    private static final long DAY_TICKS = 24000L;
    /** 白天突脸发书窗口（tick）。 */
    private static final long BOOK_START = 6000L;
    private static final long BOOK_END = 12000L;
    /** 晚上追杀主任窗口（tick）。 */
    private static final long NIGHT_START = 13000L;
    private static final long NIGHT_END = 23000L;
    /** 突脸演出停留 tick。 */
    private static final int CUTSCENE_TICKS = 20;
    /** 突脸实体站在玩家面前距离（格）。 */
    private static final double SPAWN_DIST = 2.0D;
    /** 晚上追杀主任生成在玩家周围距离（格）。 */
    private static final double HUNTER_SPAWN_DIST = 60.0D;
    /** 晚上主任落点尝试的随机方向次数。 */
    private static final int HUNTER_SPAWN_TRIES = 8;
    private static final int BLINDNESS_TICKS = 60;
    private static final int FREEZE_AMPLIFIER = 255;

    private static final String DAY2_SCARED_KEY = "gose_day2_sleep_scared";
    private static final String DAY2_DAY_KEY = "gose_day2_day";
    /** 白天突脸已掉落通知书（只触发一次）。 */
    private static final String BOOK_GIVEN_KEY = "gose_day3_book";
    /** 追杀主任已被玩家反杀：当晚及之后不再重新刷新。 */
    private static final String HUNTER_SLAIN_KEY = "gose_day3_hunter_slain";

    private static final Map<UUID, Cutscene> ACTIVE = new HashMap<>();
    private static final Map<UUID, TzrEntity> HUNTERS = new HashMap<>();

    private threeday() {
    }

    /** 调试：立即排程白天突脸发书，绕过门槛与窗口。 */
    public static boolean scheduleBookNow(ServerPlayer player) {
        if (ACTIVE.containsKey(player.getUUID())) {
            return false;
        }
        ACTIVE.put(player.getUUID(), new Cutscene(player, null, CUTSCENE_TICKS, false));
        return true;
    }

    /** 调试：立即在玩家周围刷出追杀主任，绕过门槛与夜间窗口。 */
    public static boolean spawnHunterNow(ServerPlayer player) {
        return spawnHunter(player);
    }

    /** 重置：清除 day3 演出标记与残留实体，允许再次触发。 */
    public static void reset(ServerPlayer player) {
        Cutscene cut = ACTIVE.remove(player.getUUID());
        if (cut != null && cut.actor != null && cut.actor.isAlive()) {
            cut.actor.discard();
        }
        TzrEntity hunter = HUNTERS.remove(player.getUUID());
        if (hunter != null && hunter.isAlive()) {
            hunter.discard();
        }
        player.getPersistentData().remove(BOOK_GIVEN_KEY);
        player.getPersistentData().remove(HUNTER_SLAIN_KEY);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        ACTIVE.entrySet().removeIf(entry -> tickCutscene(entry.getValue()));
        tickHunters(server);

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (canBook(player)) {
                ACTIVE.put(player.getUUID(),
                        new Cutscene(player, null, CUTSCENE_TICKS, false));
            }
            if (canHunt(player)) {
                spawnHunter(player);
            }
        }
    }

    private static boolean canBook(ServerPlayer player) {
        if (player.level().isClientSide() || player.isCreative() || player.isSpectator()) {
            return false;
        }
        if (!player.getPersistentData().getBoolean(DAY2_SCARED_KEY)) {
            return false;
        }
        if (!isDay3(player)) {
            return false;
        }
        if (ACTIVE.containsKey(player.getUUID())) {
            return false;
        }
        if (player.getPersistentData().getBoolean(BOOK_GIVEN_KEY)) {
            return false;
        }
        if (!player.onGround()) {
            return false;
        }
        long time = player.level().getDayTime() % DAY_TICKS;
        return time >= BOOK_START && time <= BOOK_END;
    }

    private static boolean canHunt(ServerPlayer player) {
        if (player.level().isClientSide() || player.isCreative() || player.isSpectator()) {
            return false;
        }
        if (!player.getPersistentData().getBoolean(BOOK_GIVEN_KEY)) {
            return false;
        }
        if (player.getPersistentData().getBoolean(HUNTER_SLAIN_KEY)) {
            return false;
        }
        // 发书后即进入追杀阶段：当晚及之后每个夜间窗口都刷一名主任，直到玩家死亡或反杀；
        // 不再限制必须是 day3 当天。
        if (HUNTERS.containsKey(player.getUUID())) {
            return false;
        }
        long time = player.level().getDayTime() % DAY_TICKS;
        return time >= NIGHT_START && time <= NIGHT_END;
    }

    private static int currentDay(ServerPlayer player) {
        return (int) (player.level().getDayTime() / DAY_TICKS);
    }

    /**
     * day2 睡觉惊吓成功后，次日起一直处于 day3 阶段；白天发书没打上标记就留在当天补演，
     * 不限制必须是 day2Day+1 当天。day2 未记录则不满足。
     */
    private static boolean isDay3(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        if (!data.contains(DAY2_DAY_KEY)) {
            return false;
        }
        int day2Day = data.getInt(DAY2_DAY_KEY);
        return day2Day >= 0 && currentDay(player) >= day2Day + 1;
    }

    private static boolean tickCutscene(Cutscene cut) {
        ServerPlayer player = cut.player;
        if (!player.isAlive() || player.level().isClientSide()) {
            cleanup(cut);
            return true;
        }
        if (!cut.started) {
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
        cut.started = true;
    }

    private static void finish(Cutscene cut) {
        if (cut.actor != null && cut.actor.isAlive()) {
            ItemStack book = buildBook(cut.player);
            ItemEntity drop = new ItemEntity(cut.actor.level(),
                    cut.actor.getX(), cut.actor.getY(), cut.actor.getZ(), book);
            cut.actor.level().addFreshEntity(drop);
            cut.actor.discard();
        }
        cut.player.getPersistentData().putBoolean(BOOK_GIVEN_KEY, true);
    }

    /** 构造「处决通知书」成书：作者主任，正文写明玩家扣满 5 分、今晚是死期。 */
    private static ItemStack buildBook(ServerPlayer player) {
        ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
        String name = player.getGameProfile().getName();
        Component page = Component.literal(name + " 在3天前扣满5分，\n所以今晚是 " + name + " 的死期。");
        WrittenBookContent content = new WrittenBookContent(
                Filterable.passThrough("处决通知书"),
                "主任",
                0,
                List.of(Filterable.passThrough(page)),
                true);
        book.set(DataComponents.WRITTEN_BOOK_CONTENT, content);
        return book;
    }

    private static boolean spawnHunter(ServerPlayer player) {
        Level level = player.level();
        Vec3 pos = resolveHunterSpawn(player);
        if (pos == null) {
            return false;
        }
        TzrEntity hunter = Entity.tzr.get().create(level);
        if (hunter == null) {
            return false;
        }
        hunter.moveTo(pos.x, pos.y, pos.z, 0.0F, 0.0F);
        hunter.setHunter(true);
        hunter.setPersistenceRequired();
        level.addFreshEntity(hunter);
        HUNTERS.put(player.getUUID(), hunter);
        return true;
    }

    /** 在玩家周围 HUNTER_SPAWN_DIST 格随机方向多次尝试找落地支撑；找不到返回 null。 */
    private static Vec3 resolveHunterSpawn(ServerPlayer player) {
        Level level = player.level();
        for (int t = 0; t < HUNTER_SPAWN_TRIES; t++) {
            double angle = player.getRandom().nextDouble() * Math.PI * 2.0D;
            double x = player.getX() + Math.cos(angle) * HUNTER_SPAWN_DIST;
            double z = player.getZ() + Math.sin(angle) * HUNTER_SPAWN_DIST;
            for (int dy = 4; dy >= -8; dy--) {
                double y = player.getY() + dy;
                BlockPos foot = BlockPos.containing(x, y, z);
                BlockPos head = foot.above();
                boolean footFree = level.getBlockState(foot).getCollisionShape(level, foot).isEmpty();
                boolean headFree = level.getBlockState(head).getCollisionShape(level, head).isEmpty();
                boolean solidBelow = !level.getBlockState(foot.below()).getCollisionShape(level, foot.below()).isEmpty();
                if (footFree && headFree && solidBelow) {
                    return new Vec3(x, y, z);
                }
            }
        }
        return null;
    }

    /** 追杀主任：玩家死亡、离线、主任尸体消失或天亮后清除。 */
    private static void tickHunters(MinecraftServer server) {
        Iterator<Map.Entry<UUID, TzrEntity>> it = HUNTERS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, TzrEntity> entry = it.next();
            TzrEntity hunter = entry.getValue();
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            boolean expired = player == null || !player.isAlive() || !hunter.isAlive() || huntOver(player);
            if (expired) {
                if (hunter.isAlive()) {
                    hunter.discard();
                }
                it.remove();
            }
        }
    }

    /** 追杀主任被玩家反杀：记下标记，当晚及之后不再重新刷新。 */
    @SubscribeEvent
    public static void onHunterKilled(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof TzrEntity hunter) || !hunter.isHunter()) {
            return;
        }
        if (!(event.getSource().getEntity() instanceof Player)) {
            return;
        }
        MinecraftServer server = hunter.level().getServer();
        if (server == null) {
            return;
        }
        for (Map.Entry<UUID, TzrEntity> entry : HUNTERS.entrySet()) {
            if (entry.getValue() == hunter) {
                ServerPlayer victim = server.getPlayerList().getPlayer(entry.getKey());
                if (victim != null) {
                    victim.getPersistentData().putBoolean(HUNTER_SLAIN_KEY, true);
                }
            }
        }
    }

    private static boolean huntOver(ServerPlayer player) {
        long time = player.level().getDayTime() % DAY_TICKS;
        return time < NIGHT_START || time > NIGHT_END;
    }

    /** 调试：逐项输出 day3 白天发书 / 夜间追杀的前置条件实时状态。 */
    public static String debugStatus(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        long time = player.level().getDayTime() % DAY_TICKS;
        boolean creative = player.isCreative();
        boolean spectator = player.isSpectator();
        boolean day2Scared = data.getBoolean(DAY2_SCARED_KEY);
        int day2Day = data.contains(DAY2_DAY_KEY) ? data.getInt(DAY2_DAY_KEY) : -1;
        int day = currentDay(player);
        boolean day3Ok = isDay3(player);
        boolean bookGiven = data.getBoolean(BOOK_GIVEN_KEY);
        boolean active = ACTIVE.containsKey(player.getUUID());
        TzrEntity hunter = HUNTERS.get(player.getUUID());
        boolean hunterAlive = hunter != null && hunter.isAlive();
        boolean bookWindow = time >= BOOK_START && time <= BOOK_END;
        boolean nightWindow = time >= NIGHT_START && time <= NIGHT_END;

        return "[白天发书] creative=" + creative + " spectator=" + spectator
                + " day2Scared=" + day2Scared + " day2Day=" + day2Day
                + " currentDay=" + day + " day3Ok=" + day3Ok
                + " bookGiven=" + bookGiven + " active=" + active
                + " bookWindow=" + bookWindow + " time=" + time
                + " => 前提满足=" + canBook(player)
                + "  ||  [夜间追杀] bookGiven=" + bookGiven
                + " hunterAlive=" + hunterAlive + " nightWindow=" + nightWindow
                + " => 前提满足=" + canHunt(player);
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
        private int ticksLeft;
        private boolean started;

        private Cutscene(ServerPlayer player, TzrEntity actor, int ticksLeft, boolean started) {
            this.player = player;
            this.actor = actor;
            this.ticksLeft = ticksLeft;
            this.started = started;
        }
    }
}
