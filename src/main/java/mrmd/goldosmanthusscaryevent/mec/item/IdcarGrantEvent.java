package mrmd.goldosmanthusscaryevent.mec.item;

import mrmd.goldosmanthusscaryevent.reg.Itemreg;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import static mrmd.goldosmanthusscaryevent.MainClass.MODID;

/**
 * 开局给一张学校定位仪（idcar）：每个玩家只发一次，持久标记防止重进/重生重复发放。
 */
@EventBusSubscriber(modid = MODID)
public class IdcarGrantEvent {

    /** 已发过定位仪的持久化 NBT 键。 */
    private static final String GIVEN_KEY = "gose_idcar_given";

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (player.getPersistentData().getBoolean(GIVEN_KEY)) {
            return;
        }
        player.getPersistentData().putBoolean(GIVEN_KEY, true);
        ItemStack card = new ItemStack(Itemreg.IDCAR.get());
        if (!player.getInventory().add(card)) {
            player.drop(card, false);
        }
    }
}
