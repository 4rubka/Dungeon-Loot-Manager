package com.rubka.dungeonloot.command;

import com.rubka.dungeonloot.DungeonLootPlugin;
import com.rubka.dungeonloot.gui.DungeonLootMenuListener;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class DungeonLootCommand implements CommandExecutor {
    private final DungeonLootPlugin plugin;
    private final DungeonLootMenuListener menuListener;

    public DungeonLootCommand(DungeonLootPlugin plugin, DungeonLootMenuListener menuListener) {
        this.plugin = plugin;
        this.menuListener = menuListener;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(color(plugin.getChatPrefix() + "&cOnly players can open GUI menu."));
            return true;
        }

        menuListener.openMainMenu(player);
        return true;
    }

    private String color(String text) {
        return ChatColor.translateAlternateColorCodes('&', text);
    }
}
