package com.rubka.dungeonloot.model;

import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Random;

public class LootVariant {
    private double weight;
    private final List<LootEntry> entries;

    public LootVariant(double weight) {
        this.weight = Math.max(0.01D, weight);
        this.entries = new ArrayList<>();
    }

    public double getWeight() {
        return weight;
    }

    public void setWeight(double weight) {
        this.weight = Math.max(0.01D, weight);
    }

    public List<LootEntry> getEntries() {
        return Collections.unmodifiableList(entries);
    }

    public void addEntry(LootEntry entry) {
        entries.add(entry);
    }

    public LootEntry removeEntry(int index) {
        if (index < 0 || index >= entries.size()) {
            return null;
        }
        return entries.remove(index);
    }

    public List<ItemStack> rollLoot(Random random) {
        List<ItemStack> rolled = new ArrayList<>();
        for (LootEntry entry : entries) {
            ItemStack item = entry.rollItem(random);
            if (item != null && !item.getType().isAir()) {
                rolled.add(item);
            }
        }
        return rolled;
    }

    public boolean isEmpty() {
        return entries.isEmpty();
    }

    @Override
    public String toString() {
        return "LootVariant{" +
                "weight=" + weight +
                ", entries=" + entries +
                '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof LootVariant that)) return false;
        return Double.compare(that.weight, weight) == 0 && Objects.equals(entries, that.entries);
    }

    @Override
    public int hashCode() {
        return Objects.hash(weight, entries);
    }
}
