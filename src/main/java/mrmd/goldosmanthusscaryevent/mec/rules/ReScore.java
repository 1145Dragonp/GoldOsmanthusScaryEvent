package mrmd.goldosmanthusscaryevent.mec.rules;

import mrmd.goldosmanthusscaryevent.mec.entity.tzrsmec.TzrEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

import static mrmd.goldosmanthusscaryevent.MainClass.MODID;

/**
 * 重置逻辑：玩家被主任（{@link TzrEntity}）击杀后，重置分数并清除所有规则扣分标记。
 */
@EventBusSubscriber(modid = MODID)
public class ReScore {

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        if (player.level().isClientSide()) {
            return;
        }
        if (!(event.getSource().getEntity() instanceof TzrEntity)) {
            return;
        }
        PlayScore.reset(player);
    }
}
