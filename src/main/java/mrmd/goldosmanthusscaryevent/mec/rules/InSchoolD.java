package mrmd.goldosmanthusscaryevent.mec.rules;

import mrmd.goldosmanthusscaryevent.mec.entity.kzxsmec.KzxEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

/**
 * "是否在学校"判定：实时检测该玩家水平四周内是否存在存活的孔子像。
 * <p>
 * 按玩家逐个判断，不再用全局静态布尔缓存——多人同服时一人在校不会误判其他人。
 */
public final class InSchoolD {

    /** 四面检索半径（格）。 */
    private static final double RANGE = 21.0D;

    private InSchoolD() {
    }

    /** 判断指定玩家附近是否存在存活的孔子像（在校内）。 */
    public static boolean isInSchool(Player player) {
        if (player == null) {
            return false;
        }
        AABB box = player.getBoundingBox().inflate(RANGE, RANGE, RANGE);
        return !player.level().getEntitiesOfClass(KzxEntity.class, box, entity -> entity.isAlive()).isEmpty();
    }
}
