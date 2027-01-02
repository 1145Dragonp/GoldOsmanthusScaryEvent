package mrmd.goldosmanthusscaryevent.mec.entity.ruleslist;


import mrmd.goldosmanthusscaryevent.mec.rules.InSchoolD;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.decoration.Painting;
import net.minecraft.world.level.Level;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import static mrmd.goldosmanthusscaryevent.MainClass.MODID;

/**
 * 告示画交互：校内右键 gose:notice 这幅画时，向玩家发送校规 HUD 包；校外点击不响应。
 */
@EventBusSubscriber(modid = MODID)
public class EntityCEvent {

    private static final ResourceLocation NOTICE_ID =
            ResourceLocation.fromNamespaceAndPath(MODID, "notice");

    @SubscribeEvent
    public static void rlce(PlayerInteractEvent.EntityInteract event) {
        Level level = (Level) event.getLevel();
        if (level.isClientSide()) return;
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        if (!(event.getTarget() instanceof Painting painting)) return;
        if (!isNotice(painting)) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!InSchoolD.isInSchool(player)) return;

        player.connection.send(NoticeRulesPayload.INSTANCE);
        event.setCanceled(true);
    }

    private static boolean isNotice(Painting painting) {
        return painting.getVariant().unwrapKey()
                .map(key -> key.location().equals(NOTICE_ID))
                .orElse(false);
    }
}
