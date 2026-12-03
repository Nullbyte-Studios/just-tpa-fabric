package de.justplayer.tpa.commands;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import de.justplayer.tpa.Plugin;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;

/**
 * Bridges Brigadier to the Bukkit-style {@code onCommand(sender, args)} executors,
 * so the command classes stay close to upstream.
 */
public class CommandRegistrar {
    /** Bukkit's CommandExecutor shape, minus the unused Command/alias arguments. */
    public interface Executor {
        boolean onCommand(CommandSourceStack sender, String[] args);
    }

    private final Plugin plugin;

    public CommandRegistrar(Plugin plugin) {
        this.plugin = plugin;
    }

    /**
     * @param takesPlayer adds an optional {@code <player>} argument with online-player suggestions;
     *                    executors validate the argument count themselves, like on Bukkit.
     */
    public void register(String name, String permission, boolean takesPlayer, Executor executor) {
        CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) -> {
            var command = Commands.literal(name)
                    .requires(source -> plugin.hasPermission(source, permission))
                    .executes(ctx -> run(executor, ctx, new String[0]));

            if (takesPlayer) {
                command.then(Commands.argument("player", StringArgumentType.word())
                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(ctx.getSource().getServer().getPlayerNames(), builder))
                        .executes(ctx -> run(executor, ctx, new String[]{StringArgumentType.getString(ctx, "player")})));
            }

            dispatcher.register(command);
        });
    }

    private static int run(Executor executor, CommandContext<CommandSourceStack> ctx, String[] args) {
        return executor.onCommand(ctx.getSource(), args) ? 1 : 0;
    }
}
