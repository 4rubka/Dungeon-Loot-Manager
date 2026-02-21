package com.rubka.dungeonloot.model;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Random;

public class DungeonConfig {
    private LootMode mode;
    private final Map<String, LootVariant> variations;

    public DungeonConfig() {
        this.mode = LootMode.REPLACE;
        this.variations = new LinkedHashMap<>();
    }

    public LootMode getMode() {
        return mode;
    }

    public void setMode(LootMode mode) {
        this.mode = mode == null ? LootMode.REPLACE : mode;
    }

    public Map<String, LootVariant> getVariations() {
        return Collections.unmodifiableMap(variations);
    }

    public LootVariant getVariation(String variationId) {
        return variations.get(variationId);
    }

    public void putVariation(String variationId, LootVariant variant) {
        variations.put(variationId, variant);
    }

    public LootVariant removeVariation(String variationId) {
        return variations.remove(variationId);
    }

    public boolean isEmpty() {
        return variations.isEmpty();
    }

    public Optional<LootVariant> pickVariant(Random random) {
        if (variations.isEmpty()) {
            return Optional.empty();
        }

        double totalWeight = 0.0D;
        for (LootVariant variant : variations.values()) {
            totalWeight += Math.max(0.01D, variant.getWeight());
        }

        if (totalWeight <= 0.0D) {
            return Optional.empty();
        }

        double roll = random.nextDouble() * totalWeight;
        double passed = 0.0D;

        for (LootVariant variant : variations.values()) {
            passed += Math.max(0.01D, variant.getWeight());
            if (roll <= passed) {
                return Optional.of(variant);
            }
        }

        return Optional.ofNullable(variations.values().stream().reduce((first, second) -> second).orElse(null));
    }
}
