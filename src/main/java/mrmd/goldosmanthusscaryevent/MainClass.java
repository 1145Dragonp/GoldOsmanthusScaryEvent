package mrmd.goldosmanthusscaryevent;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;


import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import mrmd.goldosmanthusscaryevent.mec.entity.kzxsmec.KzxEntity;
import mrmd.goldosmanthusscaryevent.mec.entity.tzrsmec.TzrEntity;
import mrmd.goldosmanthusscaryevent.mec.entity.tzrsmec.TzrFlashNetworking;
import mrmd.goldosmanthusscaryevent.mec.entity.ruleslist.NoticeRulesNetworking;
import mrmd.goldosmanthusscaryevent.mec.rules.ScreenshotNetworking;
import mrmd.goldosmanthusscaryevent.mec.item.IdcarNetworking;
import mrmd.goldosmanthusscaryevent.reg.*;

/**
 * 模组主类，放在根包。
 * <p>
 * 这里只做三件事：声明 modid、注册配置、把各功能的初始化挂到生命周期上。
 * 具体功能各自在自己包里（例如 {@code craftcost}），mixin 只放在 {@code mixin} 包。
 */
@Mod(MainClass.MODID)
public class MainClass {
    public static final String MODID = "gose";
    public static final Logger LOGGER = LogUtils.getLogger();

    public MainClass(IEventBus modEventBus, ModContainer modContainer) {
        modEventBus.addListener(this::commonSetup);
        Block.r(modEventBus);
        Itemreg.r(modEventBus);
        Tab.r(modEventBus);
        Entity.r(modEventBus);
        WorldgenReg.r(modEventBus);
        modEventBus.addListener(TzrEntity::registerAttributes);
    modEventBus.addListener(KzxEntity::registerAttributes);
    modEventBus.addListener(TzrFlashNetworking::register);
    modEventBus.addListener(NoticeRulesNetworking::register);
    modEventBus.addListener(ScreenshotNetworking::register);
    modEventBus.addListener(IdcarNetworking::register);


    }

    private void commonSetup(FMLCommonSetupEvent event) {


    }
}
