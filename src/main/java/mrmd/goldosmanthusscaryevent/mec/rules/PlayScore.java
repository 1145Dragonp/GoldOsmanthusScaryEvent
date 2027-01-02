package mrmd.goldosmanthusscaryevent.mec.rules;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

/**
 * 玩家扣分制：每个玩家初始 5 分，分数直接存进玩家持久化 NBT，重进/重启存档不丢失。
 * 每条规则在重置前对同一玩家只扣一次；扣分后在聊天框打出扣分记录。
 */
public final class PlayScore {

    /** 初始分数。 */
    public static final int INITIAL_SCORE = 5;
    /** 分数下限。 */
    private static final int MIN_SCORE = 0;
    /** 持久化 NBT 键。 */
    private static final String SCORE_KEY = "gose_score";
    /** 规则已扣分标记的 NBT 键前缀。 */
    private static final String FLAG_PREFIX = "gose_flag_";
    /** 扣满（分数到 0）所在自然日（第几天）的 NBT 键；扣满次日才算第 1 天追杀阶段。 */
    private static final String PENALTY_DAY_KEY = "gose_penalty_day";
    /** 一天的 tick 数。 */
    private static final long DAY_TICKS = 24000L;

    private PlayScore() {
    }

    public static int getScore(Player player) {
        CompoundTag data = player.getPersistentData();
        return data.contains(SCORE_KEY) ? data.getInt(SCORE_KEY) : INITIAL_SCORE;
    }

    /**
     * 扣减指定玩家分数，不低于下限，并在聊天框打出扣分记录。
     *
     * @return 实际扣减的分数（已到下限则为 0）
     */
    public static int deduct(Player player, int amount) {
        if (amount <= 0) {
            return 0;
        }
        int before = getScore(player);
        int after = Math.max(MIN_SCORE, before - amount);
        setScore(player, after);

        int actual = before - after;
        if (actual > 0) {
            // 只有本次首次扣满到 0 才记录武装日；已是 0 的后续扣分不再刷新该日，避免拨时间后脱节。
            if (before > MIN_SCORE && after == MIN_SCORE) {
                markPenaltyDay(player);
            }
            player.sendSystemMessage(Component.translatable("gose.score.deduct", actual, after));
        }
        return actual;
    }

    /**
     * 每条规则只扣一次：满分时自动重置并清除历史标记；非满分且该规则已扣过则跳过。
     * <p>
     * 标记与"是否为初始满分"挂钩：分数等于 {@link #INITIAL_SCORE} 即视为全部未扣过，
     * 残留旧标记被自动清掉；只有分数低于满分时标记才生效。
     *
     * @param rule 规则标识，不同规则传不同名字
     */
    public static void deductOnce(Player player, int amount, String rule) {
        if (getScore(player) == INITIAL_SCORE) {
            // 满分状态自动重置：清掉历史规则标记与扣分日，避免残留旧标记锁死。
            clearFlags(player);
            player.getPersistentData().remove(PENALTY_DAY_KEY);
        } else if (isRulePenalized(player, rule)) {
            return;
        }
        int actual = deduct(player, amount);
        if (actual > 0) {
            markRulePenalized(player, rule);
        }
    }

    public static boolean isRulePenalized(Player player, String rule) {
        return player.getPersistentData().getBoolean(FLAG_PREFIX + rule);
    }

    public static void markRulePenalized(Player player, String rule) {
        player.getPersistentData().putBoolean(FLAG_PREFIX + rule, true);
    }

    public static void setScore(Player player, int score) {
        player.getPersistentData().putInt(SCORE_KEY, Math.max(MIN_SCORE, score));
    }

    /**
     * 扣满（分数到 0）所在自然日；未扣满返回 -1。
     * 第 1 天演出只在扣满之后的次日（currentDay &gt; penaltyDay）才允许触发。
     */
    public static int getPenaltyDay(Player player) {
        CompoundTag data = player.getPersistentData();
        return data.contains(PENALTY_DAY_KEY) ? data.getInt(PENALTY_DAY_KEY) : -1;
    }

    /** 记录本次扣分所在的自然日。 */
    private static void markPenaltyDay(Player player) {
        int day = (int) (player.level().getDayTime() / DAY_TICKS);
        player.getPersistentData().putInt(PENALTY_DAY_KEY, day);
    }

    /** 重置分数并清除所有规则已扣分标记。 */
    public static void reset(Player player) {
        setScore(player, INITIAL_SCORE);
        clearFlags(player);
        player.getPersistentData().remove(PENALTY_DAY_KEY);
    }

    /** 清除该玩家全部规则已扣分标记（先复制键列表再删，避免边遍历边删漏删）。 */
    private static void clearFlags(Player player) {
        CompoundTag data = player.getPersistentData();
        for (String key : new java.util.ArrayList<>(data.getAllKeys())) {
            if (key.startsWith(FLAG_PREFIX)) {
                data.remove(key);
            }
        }
    }
}
