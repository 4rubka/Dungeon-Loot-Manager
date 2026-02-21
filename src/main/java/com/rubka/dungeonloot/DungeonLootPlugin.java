package com.rubka.dungeonloot;

import com.rubka.dungeonloot.command.DungeonLootCommand;
import com.rubka.dungeonloot.config.DungeonLootRepository;
import com.rubka.dungeonloot.gui.DungeonLootMenuListener;
import com.rubka.dungeonloot.listener.LootGenerateListener;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public class DungeonLootPlugin extends JavaPlugin {
    private DungeonLootRepository repository;
    private DungeonLootMenuListener menuListener;

    private boolean fallbackToVanillaIfNoVariant;
    private String chatPrefix;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        this.repository = new DungeonLootRepository(this);
        this.repository.reload();
        refreshRuntimeSettings();
        this.menuListener = new DungeonLootMenuListener(this, repository);

        registerCommand();
        getServer().getPluginManager().registerEvents(
                new LootGenerateListener(repository, () -> fallbackToVanillaIfNoVariant),
                this
        );
        getServer().getPluginManager().registerEvents(menuListener, this);

        getLogger().info("DungeonLootManager enabled. Loaded " + repository.getAllConfigs().size() + " configured dungeons.");
    }

    @Override
    public void onDisable() {
        if (repository != null) {
            repository.save();
        }
    }

    public void refreshRuntimeSettings() {
        this.fallbackToVanillaIfNoVariant = getConfig().getBoolean("settings.fallback-to-vanilla-if-no-variant", true);
        this.chatPrefix = getConfig().getString("settings.chat-prefix", "&6[DungeonLoot]&r ");
    }

    public String getChatPrefix() {
        return chatPrefix;
    }

    public DungeonLootRepository getRepository() {
        return repository;
    }

    private void registerCommand() {
        PluginCommand command = getCommand("dungeonloot");
        if (command == null) {
            getLogger().severe("Command 'dungeonloot' is missing from plugin.yml. Disabling plugin.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        command.setExecutor(new DungeonLootCommand(this, menuListener));
    }
}
