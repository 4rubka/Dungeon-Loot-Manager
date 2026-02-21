package com.rubka.dungeonloot.model;

public enum LootMode {
    REPLACE,
    APPEND;

    public static LootMode fromString(String value, LootMode fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        try {
            return LootMode.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException ignored) {
            return fallback;
        }
    }
}
