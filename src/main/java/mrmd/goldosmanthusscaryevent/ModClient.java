package mrmd.goldosmanthusscaryevent;

import mrmd.goldosmanthusscaryevent.mec.entity.client.KzxRenderer;
import mrmd.goldosmanthusscaryevent.mec.entity.client.TzrRenderer;
import mrmd.goldosmanthusscaryevent.reg.Block;
import mrmd.goldosmanthusscaryevent.reg.Entity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

// This class will not load on dedicated servers. Accessing client side code from here is safe.
@Mod(value = MainClass.MODID, dist = Dist.CLIENT)
// You can use EventBusSubscriber to automatically register all static methods in the class annotated with @SubscribeEvent
@EventBusSubscriber(modid = MainClass.MODID, value = Dist.CLIENT)
public class ModClient {
    public ModClient(ModContainer container) {
        // Allows NeoForge to create a config screen for this mod's configs.
        // The config screen is accessed by going to the Mods screen > clicking on your mod > clicking on config.
        // Do not forget to add translations for your config options to the en_us.json file.
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }

    @SubscribeEvent
    static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(Entity.tzr.get(), TzrRenderer::new);
        event.registerEntityRenderer(Entity.kzx.get(), KzxRenderer::new);
    }

    @SubscribeEvent
    static void onClientSetup(FMLClientSetupEvent event) {
        ItemBlockRenderTypes.setRenderLayer(Block.iron_door.get(), RenderType.TRANSLUCENT);
        MainClass.LOGGER.info("[{}] client setup, player = {}", MainClass.MODID,
                Minecraft.getInstance().getUser().getName());
    }
}
