package com.rubka.dungeonloot.config;

import com.rubka.dungeonloot.model.DungeonConfig;
import com.rubka.dungeonloot.model.LootEntry;
import com.rubka.dungeonloot.model.LootMode;
import com.rubka.dungeonloot.model.LootVariant;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.loot.LootTables;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class DungeonLootRepository {
    private static final String DUNGEONS_PATH = "dungeons";

    private final JavaPlugin plugin;
    private final File file;
    private final Set<String> availableDungeonIds;

    private final Map<String, DungeonConfig> configs;

    public DungeonLootRepository(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "dungeons.yml");
        this.availableDungeonIds = Collections.unmodifiableSet(loadAvailableDungeonIds());
        this.configs = new LinkedHashMap<>();
    }

    public void reload() {
        ensureFileExists();

        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        configs.clear();

        ConfigurationSection dungeonsSection = yaml.getConfigurationSection(DUNGEONS_PATH);
        if (dungeonsSection == null) {
            return;
        }

        for (String rawDungeonId : dungeonsSection.getKeys(false)) {
            String dungeonId = normalizeDungeonId(rawDungeonId);
            if (dungeonId == null || dungeonId.isBlank()) {
                continue;
            }

            ConfigurationSection dungeonSection = dungeonsSection.getConfigurationSection(rawDungeonId);
            if (dungeonSection == null) {
                continue;
            }

            DungeonConfig dungeonConfig = new DungeonConfig();
            dungeonConfig.setMode(LootMode.fromString(dungeonSection.getString("mode"), LootMode.REPLACE));

            ConfigurationSection variationsSection = dungeonSection.getConfigurationSection("variations");
            if (variationsSection != null) {
                for (String variationIdRaw : variationsSection.getKeys(false)) {
                    String variationId = normalizeVariantId(variationIdRaw);
                    if (variationId == null || variationId.isBlank()) {
                        continue;
                    }

                    ConfigurationSection variationSection = variationsSection.getConfigurationSection(variationIdRaw);
                    if (variationSection == null) {
                        continue;
                    }

                    LootVariant variant = new LootVariant(variationSection.getDouble("weight", 1.0D));
                    ConfigurationSection itemsSection = variationSection.getConfigurationSection("items");
                    if (itemsSection != null) {
                        List<String> itemKeys = new ArrayList<>(itemsSection.getKeys(false));
                        itemKeys.sort((a, b) -> {
                            try {
                                return Integer.compare(Integer.parseInt(a), Integer.parseInt(b));
                            } catch (NumberFormatException ignored) {
                                return a.compareToIgnoreCase(b);
                            }
                        });

                        for (String itemKey : itemKeys) {
                            String basePath = itemKey + ".";
                            ItemStack item = itemsSection.getItemStack(basePath + "item");
                            if (item == null || item.getType().isAir()) {
                                continue;
                            }

                            double chance = sanitizeChance(itemsSection.getDouble(basePath + "chance", 1.0D));
                            int min = Math.max(1, itemsSection.getInt(basePath + "min", item.getAmount()));
                            int max = Math.max(min, itemsSection.getInt(basePath + "max", item.getAmount()));
                            variant.addEntry(new LootEntry(item, chance, min, max));
                        }
                    }

                    dungeonConfig.putVariation(variationId, variant);
                }
            }

            configs.put(dungeonId, dungeonConfig);
        }
    }

    public boolean save() {
        YamlConfiguration yaml = new YamlConfiguration();

        for (Map.Entry<String, DungeonConfig> dungeonEntry : configs.entrySet()) {
            String dungeonPath = DUNGEONS_PATH + "." + dungeonEntry.getKey();
            DungeonConfig dungeonConfig = dungeonEntry.getValue();

            yaml.set(dungeonPath + ".mode", dungeonConfig.getMode().name());

            for (Map.Entry<String, LootVariant> variantEntry : dungeonConfig.getVariations().entrySet()) {
                String variantPath = dungeonPath + ".variations." + variantEntry.getKey();
                LootVariant variant = variantEntry.getValue();

                yaml.set(variantPath + ".weight", variant.getWeight());

                int index = 0;
                for (LootEntry entry : variant.getEntries()) {
                    String itemPath = variantPath + ".items." + index;
                    yaml.set(itemPath + ".chance", sanitizeChance(entry.getChance()));
                    yaml.set(itemPath + ".min", Math.max(1, entry.getMinAmount()));
                    yaml.set(itemPath + ".max", Math.max(entry.getMinAmount(), entry.getMaxAmount()));
                    yaml.set(itemPath + ".item", entry.getItem());
                    index++;
                }
            }
        }

        try {
            yaml.save(file);
            return true;
        } catch (IOException exception) {
            plugin.getLogger().severe("Failed to save dungeons.yml: " + exception.getMessage());
            return false;
        }
    }

    public Map<String, DungeonConfig> getAllConfigs() {
        return Collections.unmodifiableMap(configs);
    }

    public DungeonConfig getConfig(String dungeonId) {
        if (dungeonId == null) {
            return null;
        }
        return configs.get(normalizeDungeonId(dungeonId));
    }

    public DungeonConfig getOrCreateConfig(String dungeonId) {
        String normalized = normalizeDungeonId(dungeonId);
        if (normalized == null) {
            return null;
        }
        return configs.computeIfAbsent(normalized, id -> new DungeonConfig());
    }

    public DungeonConfig removeConfig(String dungeonId) {
        if (dungeonId == null) {
            return null;
        }
        return configs.remove(normalizeDungeonId(dungeonId));
    }

    public boolean hasConfig(String dungeonId) {
        if (dungeonId == null) {
            return false;
        }
        return configs.containsKey(normalizeDungeonId(dungeonId));
    }

    public Set<String> getAvailableDungeonIds() {
        return availableDungeonIds;
    }

    public boolean isKnownDungeon(String dungeonId) {
        if (dungeonId == null) {
            return false;
        }
        return availableDungeonIds.contains(normalizeDungeonId(dungeonId));
    }

    public String normalizeDungeonId(String raw) {
        if (raw == null) {
            return null;
        }

        String value = raw.trim().toLowerCase();
        if (value.isBlank()) {
            return null;
        }

        if (value.startsWith("minecraft:chests/")) {
            value = value.substring("minecraft:chests/".length());
        } else if (value.startsWith("chests/")) {
            value = value.substring("chests/".length());
        } else if (value.startsWith("minecraft:")) {
            value = value.substring("minecraft:".length());
            if (value.startsWith("chests/")) {
                value = value.substring("chests/".length());
            }
        }

        return value;
    }

    public String normalizeVariantId(String raw) {
        if (raw == null) {
            return null;
        }

        String value = raw.trim().toLowerCase();
        if (value.isBlank()) {
            return null;
        }

        return value.replace(' ', '_');
    }

    public String dungeonIdFromLootTable(NamespacedKey key) {
        if (key == null) {
            return null;
        }
        if (!"minecraft".equalsIgnoreCase(key.getNamespace())) {
            return null;
        }

        String path = key.getKey();
        if (!path.startsWith("chests/")) {
            return null;
        }

        return normalizeDungeonId(path.substring("chests/".length()));
    }

    private void ensureFileExists() {
        if (!plugin.getDataFolder().exists() && !plugin.getDataFolder().mkdirs()) {
            plugin.getLogger().warning("Could not create plugin data folder: " + plugin.getDataFolder().getAbsolutePath());
        }

        if (!file.exists()) {
            plugin.saveResource("dungeons.yml", false);
        }
    }

    private Set<String> loadAvailableDungeonIds() {
        Set<String> ids = new LinkedHashSet<>();
        for (LootTables lootTable : LootTables.values()) {
            NamespacedKey key = lootTable.getKey();
            if (!"minecraft".equalsIgnoreCase(key.getNamespace())) {
                continue;
            }
            if (!key.getKey().startsWith("chests/")) {
                continue;
            }

            ids.add(normalizeDungeonId(key.getKey().substring("chests/".length())));
        }

        if (ids.isEmpty()) {
            Bukkit.getLogger().warning("DungeonLootManager: could not detect vanilla chest loot tables from API.");
        }

        return ids;
    }

    private double sanitizeChance(double value) {
        if (value < 0.0D) {
            return 0.0D;
        }
        if (value > 1.0D) {
            return 1.0D;
        }
        return value;
    }
}
