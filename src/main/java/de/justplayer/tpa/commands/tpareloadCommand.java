package de.justplayer.tpa.commands;

import de.justplayer.tpa.Plugin;

import net.minecraft.commands.CommandSourceStack;

public class tpareloadCommand implements CommandRegistrar.Executor {

    private final Plugin plugin;

    public tpareloadCommand(Plugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSourceStack sender, String[] args) {
        this.plugin.reloadConfig();
        plugin.send(sender, plugin.translate("messages.prefix") + plugin.translate("messages.reloaded"));
        return true;
    }
}
