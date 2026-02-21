package com.rubka.dungeonloot.listener;

import com.rubka.dungeonloot.config.DungeonLootRepository;
import com.rubka.dungeonloot.model.DungeonConfig;
import com.rubka.dungeonloot.model.LootMode;
import com.rubka.dungeonloot.model.LootVariant;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.world.LootGenerateEvent;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.function.BooleanSupplier;

public class LootGenerateListener implements Listener {
    private final DungeonLootRepository repository;
    private final BooleanSupplier fallbackToVanillaSupplier;
    private final Random random;

    public LootGenerateListener(DungeonLootRepository repository, BooleanSupplier fallbackToVanillaSupplier) {
        this.repository = repository;
        this.fallbackToVanillaSupplier = fallbackToVanillaSupplier;
        this.random = new Random();
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onLootGenerate(LootGenerateEvent event) {
        if (event.isPlugin()) {
            return;
        }

        String dungeonId = repository.dungeonIdFromLootTable(event.getLootTable().getKey());
        if (dungeonId == null) {
            return;
        }

        DungeonConfig config = repository.getConfig(dungeonId);
        if (config == null) {
            return;
        }

        Optional<LootVariant> variantOptional = config.pickVariant(random);
        if (variantOptional.isEmpty()) {
            if (!fallbackToVanillaSupplier.getAsBoolean() && config.getMode() == LootMode.REPLACE) {
                event.getLoot().clear();
            }
            return;
        }

        List<ItemStack> customLoot = variantOptional.get().rollLoot(random);
        if (config.getMode() == LootMode.REPLACE) {
            event.getLoot().clear();
            event.getLoot().addAll(customLoot);
            return;
        }

        event.getLoot().addAll(customLoot);
    }
}
