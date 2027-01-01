package mrmd.goldosmanthusscaryevent.mec.rules;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import static mrmd.goldosmanthusscaryevent.MainClass.MODID;

/**
 * 禁止在学校携带电子产品：玩家背包（主背包 + 副手）内出现指定电子产品即扣分。
 * <p>
 * 允许被判定的电子产品：侦测器、比较器（红色比较器）、中继器、唱片机。
 * 仅在校内生效，重置前只扣一次；判定依托 {@link InSchoolD#isInSchool()}。
 */
@EventBusSubscriber(modid = MODID)
public class HaveDZ {

    /** 本规则标识。 */
    private static final String RULE_ID = "dz";
    /** 每次违规扣分数。 */
    private static final int SCORE_PENALTY = 1;
    /** 检测间隔 tick 数。 */
    private static final int INTERVAL = 5;

    /** 属于电子产品的物品集合。 */
    private static final Item[] FORBIDDEN_ITEMS = {
            Blocks.OBSERVER.asItem(),
            Blocks.COMPARATOR.asItem(),
            Blocks.REPEATER.asItem(),
            Blocks.JUKEBOX.asItem()
    };

    private static int tickCounter = 0;

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (++tickCounter % INTERVAL != 0) {
            return;
        }
        if (!InSchoolD.isInSchool()) {
            return;
        }
        MinecraftServer server = event.getServer();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (hasForbiddenItem(player)) {
                PlayScore.deductOnce(player, SCORE_PENALTY, RULE_ID);
            }
        }
    }

    /** 主背包与副手内是否携带任一电子产品。 */
    private static boolean hasForbiddenItem(ServerPlayer player) {
        var inventory = player.getInventory();
        for (var stack : inventory.items) {
            if (isForbidden(stack.getItem())) {
                return true;
            }
        }
        for (var stack : inventory.offhand) {
            if (isForbidden(stack.getItem())) {
                return true;
            }
        }
        return false;
    }

    private static boolean isForbidden(Item item) {
        for (Item forbidden : FORBIDDEN_ITEMS) {
            if (forbidden == item) {
                return true;
            }
        }
        return false;
    }
}
