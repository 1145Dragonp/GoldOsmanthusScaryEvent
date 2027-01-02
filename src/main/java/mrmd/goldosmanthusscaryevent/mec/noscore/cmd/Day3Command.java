package mrmd.goldosmanthusscaryevent.mec.noscore.cmd;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import mrmd.goldosmanthusscaryevent.mec.noscore.threeday;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import static mrmd.goldosmanthusscaryevent.MainClass.MODID;

@EventBusSubscriber(modid = MODID)
public class Day3Command {

    private Day3Command() {
    }

    @SubscribeEvent
    public static void onRegister(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("gose")
                .requires(source -> source.hasPermission(2));

        LiteralArgumentBuilder<CommandSourceStack> day3 = Commands.literal("day3")
                .executes(Day3Command::run);

        LiteralArgumentBuilder<CommandSourceStack> reset = Commands.literal("reset")
                .executes(Day3Command::resetSelf)
                .then(Commands.argument("target", EntityArgument.player())
                        .executes(Day3Command::resetTarget));

        LiteralArgumentBuilder<CommandSourceStack> status = Commands.literal("status")
                .executes(Day3Command::status);

        LiteralArgumentBuilder<CommandSourceStack> appear = Commands.literal("appear")
                .executes(Day3Command::appear);

        day3.then(reset).then(status).then(appear);
        root.then(day3);
        event.getDispatcher().register(root);
    }

    /** 调试：直接排程白天突脸发书。 */
    private static int run(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        boolean ok = threeday.scheduleBookNow(player);
        ctx.getSource().sendSuccess(
                () -> Component.literal(ok ? "day3 突脸已排程" : "day3 突脸已在进行中"), false);
        return 1;
    }

    private static int resetSelf(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        return reset(ctx, ctx.getSource().getPlayerOrException());
    }

    private static int resetTarget(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        return reset(ctx, EntityArgument.getPlayer(ctx, "target"));
    }

    private static int reset(CommandContext<CommandSourceStack> ctx, ServerPlayer player) {
        threeday.reset(player);
        ctx.getSource().sendSuccess(
                () -> Component.literal("day3 reset: " + player.getDisplayName().getString()), false);
        return 1;
    }

    private static int status(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        ctx.getSource().sendSuccess(() -> Component.literal(threeday.debugStatus(player)), false);
        return 1;
    }

    /** 调试：直接刷出夜间追杀主任。 */
    private static int appear(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        boolean ok = threeday.spawnHunterNow(player);
        ctx.getSource().sendSuccess(
                () -> Component.literal(ok ? "追杀主任已刷出" : "未找到可落地的生成点"), false);
        return 1;
    }
}
