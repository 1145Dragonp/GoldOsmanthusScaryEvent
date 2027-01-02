package mrmd.goldosmanthusscaryevent.mec.noscore.cmd;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import static mrmd.goldosmanthusscaryevent.MainClass.MODID;

/**
 * 调试指令：快进世界天数，便于测试"扣分次日 / 阶段递进"门槛。
 * <p>
 * {@code /gose day next} 内部转调原版 {@code /time add 24000}，把时间推进一天。
 */
@EventBusSubscriber(modid = MODID)
public class DayCommand {

    private static final long DAY_TICKS = 24000L;

    private DayCommand() {
    }

    @SubscribeEvent
    public static void onRegister(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("gose")
                .requires(source -> source.hasPermission(2));
        LiteralArgumentBuilder<CommandSourceStack> day = Commands.literal("day");
        LiteralArgumentBuilder<CommandSourceStack> next = Commands.literal("next")
                .executes(DayCommand::next);
        day.then(next);
        root.then(day);
        event.getDispatcher().register(root);
    }

    private static int next(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ctx.getSource().getServer().getCommands()
                .performPrefixedCommand(ctx.getSource(), "time add " + DAY_TICKS);
        ctx.getSource().sendSuccess(() -> Component.translatable("gose.day.next"), false);
        return 1;
    }
}
