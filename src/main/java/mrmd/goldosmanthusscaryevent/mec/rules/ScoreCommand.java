package mrmd.goldosmanthusscaryevent.mec.rules;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import static mrmd.goldosmanthusscaryevent.MainClass.MODID;

/**
 * 调试指令：查看 / 设置玩家校规分数。
 * <p>
 * {@code /gose score get [玩家]} 查看分数；{@code /gose score set <玩家> <分数>} 设置分数。
 * 规则标记在分数回到满分 5 时由 {@link PlayScore} 自动清除，无需手动重置指令。
 */
@EventBusSubscriber(modid = MODID)
public class ScoreCommand {

    private ScoreCommand() {
    }

    @SubscribeEvent
    public static void onRegister(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("gose")
                .requires(source -> source.hasPermission(2));
        LiteralArgumentBuilder<CommandSourceStack> score = Commands.literal("score");

        LiteralArgumentBuilder<CommandSourceStack> get = Commands.literal("get")
                .executes(ScoreCommand::getSelf)
                .then(Commands.argument("target", EntityArgument.player())
                        .executes(ScoreCommand::getTarget));

        LiteralArgumentBuilder<CommandSourceStack> set = Commands.literal("set")
                .then(Commands.argument("target", EntityArgument.player())
                        .then(Commands.argument("value", IntegerArgumentType.integer(0))
                                .executes(ScoreCommand::setScore)));

        LiteralArgumentBuilder<CommandSourceStack> reset = Commands.literal("reset")
                .executes(ScoreCommand::resetSelf)
                .then(Commands.argument("target", EntityArgument.player())
                        .executes(ScoreCommand::resetTarget));

        score.then(get).then(set).then(reset);
        root.then(score);
        event.getDispatcher().register(root);
    }

    private static int getSelf(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        return sendScore(ctx, ctx.getSource().getPlayerOrException());
    }

    private static int getTarget(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        return sendScore(ctx, EntityArgument.getPlayer(ctx, "target"));
    }

    private static int sendScore(CommandContext<CommandSourceStack> ctx, ServerPlayer player) {
        int score = PlayScore.getScore(player);
        ctx.getSource().sendSuccess(
                () -> Component.translatable("gose.score.get", player.getDisplayName(), score), false);
        return score;
    }

    private static int setScore(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = EntityArgument.getPlayer(ctx, "target");
        int value = IntegerArgumentType.getInteger(ctx, "value");
        PlayScore.setScore(player, value);
        ctx.getSource().sendSuccess(
                () -> Component.translatable("gose.score.set", value, player.getDisplayName()), false);
        return value;
    }

    private static int resetSelf(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        return reset(ctx, ctx.getSource().getPlayerOrException());
    }

    private static int resetTarget(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        return reset(ctx, EntityArgument.getPlayer(ctx, "target"));
    }

    private static int reset(CommandContext<CommandSourceStack> ctx, ServerPlayer player) {
        PlayScore.reset(player);
        ctx.getSource().sendSuccess(
                () -> Component.translatable("gose.score.reset", player.getDisplayName()), false);
        return PlayScore.getScore(player);
    }
}
