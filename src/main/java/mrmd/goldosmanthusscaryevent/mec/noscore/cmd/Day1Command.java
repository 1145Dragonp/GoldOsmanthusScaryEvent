package mrmd.goldosmanthusscaryevent.mec.noscore.cmd;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import mrmd.goldosmanthusscaryevent.mec.noscore.oneday;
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
public class Day1Command {

    private Day1Command() {
    }

    @SubscribeEvent
    public static void onRegister(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("gose")
                .requires(source -> source.hasPermission(2));

        LiteralArgumentBuilder<CommandSourceStack> day1 = Commands.literal("day1")
                .executes(Day1Command::run);

        LiteralArgumentBuilder<CommandSourceStack> reset = Commands.literal("reset")
                .executes(Day1Command::resetSelf)
                .then(Commands.argument("target", EntityArgument.player())
                        .executes(Day1Command::resetTarget));

        LiteralArgumentBuilder<CommandSourceStack> status = Commands.literal("status")
                .executes(Day1Command::status);

        day1.then(reset).then(status);
        root.then(day1);
        event.getDispatcher().register(root);
    }

    private static int run(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        oneday.schedule(player);
        ctx.getSource().sendSuccess(
                () -> Component.translatable("gose.day1.scheduled"), false);
        return 1;
    }

    private static int resetSelf(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        return reset(ctx, ctx.getSource().getPlayerOrException());
    }

    private static int resetTarget(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        return reset(ctx, EntityArgument.getPlayer(ctx, "target"));
    }

    private static int reset(CommandContext<CommandSourceStack> ctx, ServerPlayer player) {
        oneday.reset(player);
        ctx.getSource().sendSuccess(
                () -> Component.translatable("gose.day1.reset", player.getDisplayName()), false);
        return 1;
    }

    private static int status(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        ctx.getSource().sendSuccess(() -> Component.literal(oneday.debugStatus(player)), false);
        return 1;
    }
}
