package mrmd.goldosmanthusscaryevent.mec.rules;

import mrmd.goldosmanthusscaryevent.mec.entity.kzxsmec.KzxEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import static mrmd.goldosmanthusscaryevent.MainClass.MODID;

/**
 * "是否在学校"状态：每 5 tick 检测一次，玩家水平四面各 21 格内存在孔子像即视为在校。
 * <p>
 * 其他类直接读 {@link #isInSchool()} 获取当前布尔值。
 */
@EventBusSubscriber(modid = MODID)
public class InSchoolD {

    /** 四面检索半径（格）。 */
    private static final double RANGE = 21.0D;
    /** 检测间隔 tick 数。 */
    private static final int INTERVAL = 5;

    private static boolean inSchool = false;
    private static int tickCounter = 0;

    private InSchoolD() {
    }

    public static boolean isInSchool() {
        return inSchool;
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (++tickCounter % INTERVAL != 0) {
            return;
        }
        MinecraftServer server = event.getServer();
        boolean found = false;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            AABB box = player.getBoundingBox().inflate(RANGE, RANGE, RANGE);
            if (!player.level().getEntitiesOfClass(KzxEntity.class, box, entity -> entity.isAlive()).isEmpty()) {
                found = true;
                break;
            }
        }
        inSchool = found;
    }
}
