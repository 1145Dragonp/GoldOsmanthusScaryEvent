package mrmd.goldosmanthusscaryevent.hrd.handloght;

import foundry.veil.forge.event.ForgeVeilRendererAvailableEvent;
import mrmd.goldosmanthusscaryevent.MainClass;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

/**
 * mod 总线客户端事件接线：Veil 渲染器就绪后保存光照渲染器。
 */
@EventBusSubscriber(modid = MainClass.MODID, value = Dist.CLIENT)
public final class HandLightModBusEvents {

    private HandLightModBusEvents() {
    }

    @SubscribeEvent
    static void onRendererAvailable(ForgeVeilRendererAvailableEvent event) {
        HandLightLightManager.onRendererAvailable(event.getRenderer());
    }
}
