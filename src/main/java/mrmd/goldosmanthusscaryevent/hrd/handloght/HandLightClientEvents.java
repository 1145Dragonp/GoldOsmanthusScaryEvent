package mrmd.goldosmanthusscaryevent.hrd.handloght;

import mrmd.goldosmanthusscaryevent.MainClass;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.event.level.LevelEvent;

/**
 * 游戏总线客户端事件接线：每帧更新手电筒光束，卸载世界时释放句柄。
 */
@EventBusSubscriber(modid = MainClass.MODID, value = Dist.CLIENT)
public final class HandLightClientEvents {

    private HandLightClientEvents() {
    }

    @SubscribeEvent
    static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            return;
        }
        HandLightLightManager.onRenderLevelStage(event.getCamera());
    }

    @SubscribeEvent
    static void onLevelUnload(LevelEvent.Unload event) {
        HandLightLightManager.freeLight();
    }
}
