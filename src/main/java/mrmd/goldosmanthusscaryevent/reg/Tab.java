package mrmd.goldosmanthusscaryevent.reg;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import static mrmd.goldosmanthusscaryevent.MainClass.MODID;

public class Tab {
    public static final DeferredRegister<CreativeModeTab> c = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> GOSE = c.register("gosetab", () -> CreativeModeTab.builder()
            .title(Component.translatable("gose.tab"))
            .icon(() -> new ItemStack(Itemreg.LIGHT.get()))
            .displayItems((params, output) -> {
                output.accept((Itemreg.IDCAR.get()));
                output.accept(Itemreg.LIGHT);
                output.accept(Itemreg.TZR_EGG);
                output.accept(Itemreg.KZX_EGG);
                output.accept(Itemreg.desk_item.get());
                output.accept(Itemreg.stool_item.get());
                output.accept(Itemreg.iron_door_item.get());
            })
            .build());

    public static void r(IEventBus b) {
        c.register(b);
    }
}
