package meteorshower;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * /meteorshower start [seconds] [intensity 0.1-25]
 * /meteorshower spawn <normal|big|fast|blue|rare|nether|bone|heat|mother> [count]
 * /meteorshower apocalypse
 * /meteorshower stop
 * /meteorshower status
 * Operators (gamemaster level) only.
 */
public final class MeteorCommand {
    private MeteorCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher, MeteorShowerManager manager) {
        LiteralArgumentBuilder<CommandSourceStack> spawn = Commands.literal("spawn");
        for (MeteorType type : MeteorType.values()) {
            spawn.then(Commands.literal(type.id())
                    .executes(ctx -> spawn(ctx.getSource(), manager, type, 1))
                    .then(Commands.argument("count", IntegerArgumentType.integer(1, 25))
                            .executes(ctx -> spawn(ctx.getSource(), manager, type,
                                    IntegerArgumentType.getInteger(ctx, "count")))));
        }

        dispatcher.register(Commands.literal("meteorshower")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.literal("start")
                        .executes(ctx -> start(ctx.getSource(), manager, -1, 1.0))
                        .then(Commands.argument("seconds", IntegerArgumentType.integer(5, 3600))
                                .executes(ctx -> start(ctx.getSource(), manager,
                                        IntegerArgumentType.getInteger(ctx, "seconds"), 1.0))
                                .then(Commands.argument("intensity",
                                                DoubleArgumentType.doubleArg(0.1, MeteorShowerManager.MAX_INTENSITY))
                                        .executes(ctx -> start(ctx.getSource(), manager,
                                                IntegerArgumentType.getInteger(ctx, "seconds"),
                                                DoubleArgumentType.getDouble(ctx, "intensity"))))))
                .then(spawn)
                .then(Commands.literal("apocalypse")
                        .executes(ctx -> apocalypse(ctx.getSource(), manager)))
                .then(Commands.literal("stop")
                        .executes(ctx -> stop(ctx.getSource(), manager)))
                .then(Commands.literal("status")
                        .executes(ctx -> status(ctx.getSource(), manager))));
    }

    private static int start(CommandSourceStack source, MeteorShowerManager manager, int seconds, double intensity) {
        int ticks = seconds < 0 ? manager.randomDurationTicks() : seconds * 20;
        manager.start(source.getServer(), ticks, intensity);
        source.sendSuccess(() -> Component.literal(
                "Meteor shower started for " + (ticks / 20) + "s at intensity " + intensity + "."), true);
        return Command.SINGLE_SUCCESS;
    }

    private static int apocalypse(CommandSourceStack source, MeteorShowerManager manager) {
        manager.start(source.getServer(), 90 * 20, MeteorShowerManager.MAX_INTENSITY);
        source.sendSuccess(() -> Component.literal("Apocalypse: 90 seconds at maximum intensity. Good luck."), true);
        return Command.SINGLE_SUCCESS;
    }

    private static int spawn(CommandSourceStack source, MeteorShowerManager manager, MeteorType type, int count)
            throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        for (int i = 0; i < count; i++) {
            manager.spawnMeteorNear(source.getLevel(), player, type);
        }
        source.sendSuccess(() -> Component.literal(
                "Spawned " + count + " x " + type.label().toLowerCase() + "."), true);
        return Command.SINGLE_SUCCESS;
    }

    private static int stop(CommandSourceStack source, MeteorShowerManager manager) {
        if (!manager.stop(source.getServer())) {
            source.sendFailure(Component.literal("No meteor shower is active."));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("Meteor shower stopped."), true);
        return Command.SINGLE_SUCCESS;
    }

    private static int status(CommandSourceStack source, MeteorShowerManager manager) {
        String msg = manager.isActive()
                ? "A meteor shower is active: " + manager.secondsRemaining() + "s left, intensity "
                        + (Math.round(manager.intensity() * 10.0) / 10.0) + ", "
                        + manager.activeMeteors() + " meteors in flight."
                : "No meteor shower is active.";
        source.sendSuccess(() -> Component.literal(msg), false);
        return Command.SINGLE_SUCCESS;
    }
}
