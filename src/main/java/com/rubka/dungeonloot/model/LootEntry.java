package com.rubka.dungeonloot.model;

import org.bukkit.inventory.ItemStack;

import java.util.Objects;
import java.util.Random;

public class LootEntry {
    private ItemStack item;
    private double chance;
    private int minAmount;
    private int maxAmount;

    public LootEntry(ItemStack item, double chance, int minAmount, int maxAmount) {
        this.item = item;
        this.chance = sanitizeChance(chance);
        this.minAmount = Math.max(1, minAmount);
        this.maxAmount = Math.max(this.minAmount, maxAmount);
    }

    public ItemStack getItem() {
        return item;
    }

    public void setItem(ItemStack item) {
        this.item = item;
    }

    public double getChance() {
        return chance;
    }

    public void setChance(double chance) {
        this.chance = sanitizeChance(chance);
    }

    public int getMinAmount() {
        return minAmount;
    }

    public void setMinAmount(int minAmount) {
        this.minAmount = Math.max(1, minAmount);
        if (this.maxAmount < this.minAmount) {
            this.maxAmount = this.minAmount;
        }
    }

    public int getMaxAmount() {
        return maxAmount;
    }

    public void setMaxAmount(int maxAmount) {
        this.maxAmount = Math.max(this.minAmount, maxAmount);
    }

    public ItemStack rollItem(Random random) {
        if (item == null || item.getType().isAir()) {
            return null;
        }
        if (random.nextDouble() > chance) {
            return null;
        }

        int amount = minAmount;
        if (maxAmount > minAmount) {
            amount = minAmount + random.nextInt((maxAmount - minAmount) + 1);
        }

        ItemStack clone = item.clone();
        int maxStackSize = Math.max(1, clone.getMaxStackSize());
        clone.setAmount(Math.min(amount, maxStackSize));
        return clone;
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

    @Override
    public String toString() {
        return "LootEntry{" +
                "item=" + (item == null ? "null" : item.getType()) +
                ", chance=" + chance +
                ", minAmount=" + minAmount +
                ", maxAmount=" + maxAmount +
                '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof LootEntry lootEntry)) return false;
        return Double.compare(lootEntry.chance, chance) == 0 &&
                minAmount == lootEntry.minAmount &&
                maxAmount == lootEntry.maxAmount &&
                Objects.equals(item, lootEntry.item);
    }

    @Override
    public int hashCode() {
        return Objects.hash(item, chance, minAmount, maxAmount);
    }
}
