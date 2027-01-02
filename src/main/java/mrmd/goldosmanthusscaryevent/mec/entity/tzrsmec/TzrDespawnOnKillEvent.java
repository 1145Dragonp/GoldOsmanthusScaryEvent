package mrmd.goldosmanthusscaryevent.mec.entity.tzrsmec;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

import static mrmd.goldosmanthusscaryevent.MainClass.MODID;

/**
 * 主任击杀玩家后立即自身消失：避免留在尸体旁继续鞭尸。
 */
@EventBusSubscriber(modid = MODID)
public class TzrDespawnOnKillEvent {

    @SubscribeEvent
    public static void onPlayerKilled(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(victim instanceof Player)) {
            return;
        }
        DamageSource source = event.getSource();
        if (!(source.getEntity() instanceof TzrEntity tzr)) {
            return;
        }
        tzr.discard();
    }
}
