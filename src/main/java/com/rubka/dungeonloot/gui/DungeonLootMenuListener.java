package com.rubka.dungeonloot.gui;

import com.rubka.dungeonloot.DungeonLootPlugin;
import com.rubka.dungeonloot.config.DungeonLootRepository;
import com.rubka.dungeonloot.model.DungeonConfig;
import com.rubka.dungeonloot.model.LootEntry;
import com.rubka.dungeonloot.model.LootMode;
import com.rubka.dungeonloot.model.LootVariant;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;

public class DungeonLootMenuListener implements Listener {
    private static final int MENU_SIZE = 54;
    private static final int[] LIST_SLOTS = createRange(0, 44);
    private static final int[] ENTRY_SLOTS = createRange(18, 44);

    private static final int PREV_PAGE_SLOT = 45;
    private static final int BACK_SLOT = 49;
    private static final int NEXT_PAGE_SLOT = 53;

    private final DungeonLootPlugin plugin;
    private final DungeonLootRepository repository;
    private final DecimalFormat decimalFormat;

    public DungeonLootMenuListener(DungeonLootPlugin plugin, DungeonLootRepository repository) {
        this.plugin = plugin;
        this.repository = repository;
        this.decimalFormat = new DecimalFormat("0.##");
    }

    public void openMainMenu(Player player) {
        MainMenuHolder holder = new MainMenuHolder();
        Inventory inventory = createInventory(holder, MENU_SIZE, "&8DungeonLoot Manager");

        inventory.setItem(20, item(Material.CHEST, "&6All Vanilla Dungeons",
                "&7Browse all `minecraft:chests/*` IDs",
                "&eLeft click: open list"));

        inventory.setItem(24, item(Material.ENDER_CHEST, "&aConfigured Dungeons",
                "&7Open only configured dungeons",
                "&eLeft click: open list"));

        inventory.setItem(31, item(Material.CLOCK, "&bReload Config",
                "&7Reload config.yml + dungeons.yml",
                "&eLeft click: reload"));

        inventory.setItem(49, item(Material.BARRIER, "&cClose", "&7Close this menu"));
        fillDecorations(inventory);
        player.openInventory(inventory);
    }

    private void openDungeonList(Player player, boolean configuredOnly, int requestedPage) {
        List<String> ids = new ArrayList<>();

        if (configuredOnly) {
            ids.addAll(repository.getAllConfigs().keySet());
        } else {
            ids.addAll(repository.getAvailableDungeonIds());
        }

        ids.sort(String::compareToIgnoreCase);

        int maxPage = Math.max(1, (int) Math.ceil(ids.size() / (double) LIST_SLOTS.length));
        int page = clampPage(requestedPage, maxPage);

        DungeonListHolder holder = new DungeonListHolder(configuredOnly, page, ids);
        String title = configuredOnly ? "&8Configured Dungeons" : "&8All Vanilla Dungeons";
        Inventory inventory = createInventory(holder, MENU_SIZE, title);

        int start = (page - 1) * LIST_SLOTS.length;
        for (int i = 0; i < LIST_SLOTS.length; i++) {
            int absoluteIndex = start + i;
            if (absoluteIndex >= ids.size()) {
                break;
            }

            String dungeonId = ids.get(absoluteIndex);
            boolean configured = repository.hasConfig(dungeonId);

            Material iconMaterial = configured ? Material.LIME_STAINED_GLASS : Material.CHEST;
            inventory.setItem(LIST_SLOTS[i], item(iconMaterial, "&e" + dungeonId,
                    "&7Configured: " + (configured ? "&ayes" : "&cno"),
                    "&eLeft click: " + (configured ? "open editor" : "create + open"),
                    configured ? "&6Shift + Right: delete config" : "&7Shift + Right: no action"
            ));
        }

        inventory.setItem(47, item(configuredOnly ? Material.CHEST : Material.ENDER_CHEST,
                configuredOnly ? "&6Show All Dungeons" : "&aShow Configured Only",
                "&7Switch this list mode"));

        inventory.setItem(BACK_SLOT, item(Material.ARROW, "&7Back", "&7Return to main menu"));
        inventory.setItem(PREV_PAGE_SLOT, item(Material.SPECTRAL_ARROW, "&7Previous page",
                "&7Page: &f" + page + "&7/&f" + maxPage));
        inventory.setItem(NEXT_PAGE_SLOT, item(Material.SPECTRAL_ARROW, "&7Next page",
                "&7Page: &f" + page + "&7/&f" + maxPage));

        fillDecorations(inventory);
        player.openInventory(inventory);
    }

    private void openDungeonEditor(Player player, String dungeonId, boolean returnConfiguredOnly, int returnPage) {
        DungeonConfig config = repository.getOrCreateConfig(dungeonId);
        if (config == null) {
            msg(player, "&cInvalid dungeon id.");
            openMainMenu(player);
            return;
        }

        repository.save();

        DungeonEditorHolder holder = new DungeonEditorHolder(dungeonId, returnConfiguredOnly, returnPage);
        Inventory inventory = createInventory(holder, MENU_SIZE, "&8Dungeon: &f" + dungeonId);

        inventory.setItem(4, item(Material.PAPER, "&6Dungeon Info",
                "&7ID: &f" + dungeonId,
                "&7Mode: &f" + config.getMode().name(),
                "&7Variations: &f" + config.getVariations().size()
        ));

        inventory.setItem(20, item(Material.COMPARATOR, "&bToggle Mode",
                "&7Current: &f" + config.getMode().name(),
                "&eLeft click: switch REPLACE/APPEND"
        ));

        inventory.setItem(24, item(Material.BOOK, "&aOpen Variations",
                "&7Manage loot variants for this dungeon",
                "&eLeft click: open"
        ));

        inventory.setItem(31, item(Material.BARRIER, "&cDelete Dungeon Config",
                "&7Removes all variants for this dungeon",
                "&6Shift + Right: delete"
        ));

        inventory.setItem(BACK_SLOT, item(Material.ARROW, "&7Back",
                "&7Return to previous list"));

        fillDecorations(inventory);
        player.openInventory(inventory);
    }

    private void openVariationsMenu(Player player, String dungeonId, int requestedPage,
                                    boolean returnConfiguredOnly, int returnPage) {
        DungeonConfig config = repository.getConfig(dungeonId);
        if (config == null) {
            msg(player, "&cDungeon config not found.");
            openDungeonList(player, returnConfiguredOnly, returnPage);
            return;
        }

        List<String> variationIds = new ArrayList<>(config.getVariations().keySet());
        variationIds.sort(String::compareToIgnoreCase);

        int maxPage = Math.max(1, (int) Math.ceil(variationIds.size() / (double) LIST_SLOTS.length));
        int page = clampPage(requestedPage, maxPage);

        VariationsHolder holder = new VariationsHolder(dungeonId, page, variationIds, returnConfiguredOnly, returnPage);
        Inventory inventory = createInventory(holder, MENU_SIZE, "&8Variations: &f" + dungeonId);

        int start = (page - 1) * LIST_SLOTS.length;
        for (int i = 0; i < LIST_SLOTS.length; i++) {
            int absoluteIndex = start + i;
            if (absoluteIndex >= variationIds.size()) {
                break;
            }

            String variantId = variationIds.get(absoluteIndex);
            LootVariant variant = config.getVariation(variantId);
            if (variant == null) {
                continue;
            }

            inventory.setItem(LIST_SLOTS[i], item(Material.CHEST_MINECART, "&e" + variantId,
                    "&7Weight: &f" + formatDouble(variant.getWeight()),
                    "&7Entries: &f" + variant.getEntries().size(),
                    "&eLeft click: open editor",
                    "&6Shift + Right: delete variant"
            ));
        }

        inventory.setItem(47, item(Material.ANVIL, "&aAdd Variant",
                "&7Creates new variant with auto name",
                "&eLeft click: create"));

        inventory.setItem(PREV_PAGE_SLOT, item(Material.SPECTRAL_ARROW, "&7Previous page",
                "&7Page: &f" + page + "&7/&f" + maxPage));
        inventory.setItem(BACK_SLOT, item(Material.ARROW, "&7Back", "&7Return to dungeon editor"));
        inventory.setItem(NEXT_PAGE_SLOT, item(Material.SPECTRAL_ARROW, "&7Next page",
                "&7Page: &f" + page + "&7/&f" + maxPage));

        fillDecorations(inventory);
        player.openInventory(inventory);
    }

    private void openVariantEditor(Player player, String dungeonId, String variantId, int requestedPage,
                                   boolean returnConfiguredOnly, int returnPage, int variationsPage) {
        DungeonConfig config = repository.getConfig(dungeonId);
        if (config == null) {
            msg(player, "&cDungeon config not found.");
            openDungeonList(player, returnConfiguredOnly, returnPage);
            return;
        }

        LootVariant variant = config.getVariation(variantId);
        if (variant == null) {
            msg(player, "&cVariant not found.");
            openVariationsMenu(player, dungeonId, variationsPage, returnConfiguredOnly, returnPage);
            return;
        }

        int maxPage = Math.max(1, (int) Math.ceil(variant.getEntries().size() / (double) ENTRY_SLOTS.length));
        int page = clampPage(requestedPage, maxPage);

        VariantEditorHolder holder = new VariantEditorHolder(dungeonId, variantId, page, variationsPage,
                returnConfiguredOnly, returnPage);
        Inventory inventory = createInventory(holder, MENU_SIZE,
                "&8Variant: &f" + variantId + " &7(" + dungeonId + ")");

        inventory.setItem(0, item(Material.ARROW, "&7Back", "&7Return to variations list"));
        inventory.setItem(4, item(Material.PAPER, "&6Variant Info",
                "&7Dungeon: &f" + dungeonId,
                "&7Variant: &f" + variantId,
                "&7Weight: &f" + formatDouble(variant.getWeight()),
                "&7Entries: &f" + variant.getEntries().size()
        ));

        inventory.setItem(8, item(Material.BARRIER, "&cDelete Variant",
                "&6Shift + Right: delete this variant"));

        inventory.setItem(10, item(Material.RED_STAINED_GLASS_PANE, "&cWeight -10"));
        inventory.setItem(11, item(Material.RED_STAINED_GLASS_PANE, "&cWeight -1"));
        inventory.setItem(12, item(Material.RED_STAINED_GLASS_PANE, "&cWeight -0.1"));
        inventory.setItem(13, item(Material.COMPARATOR, "&bWeight: &f" + formatDouble(variant.getWeight())));
        inventory.setItem(14, item(Material.LIME_STAINED_GLASS_PANE, "&aWeight +0.1"));
        inventory.setItem(15, item(Material.LIME_STAINED_GLASS_PANE, "&aWeight +1"));
        inventory.setItem(16, item(Material.LIME_STAINED_GLASS_PANE, "&aWeight +10"));

        int start = (page - 1) * ENTRY_SLOTS.length;
        List<LootEntry> entries = variant.getEntries();
        for (int i = 0; i < ENTRY_SLOTS.length; i++) {
            int absoluteIndex = start + i;
            if (absoluteIndex >= entries.size()) {
                break;
            }

            LootEntry entry = entries.get(absoluteIndex);
            ItemStack stack = entryDisplayItem(entry, absoluteIndex);
            inventory.setItem(ENTRY_SLOTS[i], stack);
        }

        inventory.setItem(PREV_PAGE_SLOT, item(Material.SPECTRAL_ARROW, "&7Previous page",
                "&7Page: &f" + page + "&7/&f" + maxPage));
        inventory.setItem(BACK_SLOT, item(Material.ARROW, "&7Back", "&7Return to variations"));
        inventory.setItem(50, item(Material.EMERALD, "&aAdd Item From Hand",
                "&7Hold item in main hand",
                "&eLeft click: add as new loot entry"));
        inventory.setItem(NEXT_PAGE_SLOT, item(Material.SPECTRAL_ARROW, "&7Next page",
                "&7Page: &f" + page + "&7/&f" + maxPage));

        fillDecorations(inventory);
        player.openInventory(inventory);
    }

    private void openEntryEditor(Player player, String dungeonId, String variantId, int entryIndex,
                                 int variantPage, int variationsPage,
                                 boolean returnConfiguredOnly, int returnPage) {
        LootEntry entry = getEntry(dungeonId, variantId, entryIndex);
        if (entry == null) {
            msg(player, "&cLoot entry not found.");
            openVariantEditor(player, dungeonId, variantId, variantPage,
                    returnConfiguredOnly, returnPage, variationsPage);
            return;
        }

        EntryEditorHolder holder = new EntryEditorHolder(dungeonId, variantId, entryIndex,
                variantPage, variationsPage, returnConfiguredOnly, returnPage);

        Inventory inventory = createInventory(holder, 45,
                "&8Entry #" + (entryIndex + 1) + " &7(" + variantId + ")");

        inventory.setItem(0, item(Material.ARROW, "&7Back", "&7Return to variant editor"));
        inventory.setItem(4, entryDisplayItem(entry, entryIndex));
        inventory.setItem(8, item(Material.BARRIER, "&cDelete Entry",
                "&6Shift + Right: delete this entry"));

        inventory.setItem(10, item(Material.RED_STAINED_GLASS_PANE, "&cChance -10%"));
        inventory.setItem(11, item(Material.RED_STAINED_GLASS_PANE, "&cChance -1%"));
        inventory.setItem(13, item(Material.COMPARATOR, "&bChance: &f" + formatPercent(entry.getChance())));
        inventory.setItem(15, item(Material.LIME_STAINED_GLASS_PANE, "&aChance +1%"));
        inventory.setItem(16, item(Material.LIME_STAINED_GLASS_PANE, "&aChance +10%"));

        inventory.setItem(19, item(Material.RED_STAINED_GLASS_PANE, "&cMin -10"));
        inventory.setItem(20, item(Material.RED_STAINED_GLASS_PANE, "&cMin -1"));
        inventory.setItem(22, item(Material.HOPPER, "&bMin: &f" + entry.getMinAmount()));
        inventory.setItem(24, item(Material.LIME_STAINED_GLASS_PANE, "&aMin +1"));
        inventory.setItem(25, item(Material.LIME_STAINED_GLASS_PANE, "&aMin +10"));

        inventory.setItem(28, item(Material.RED_STAINED_GLASS_PANE, "&cMax -10"));
        inventory.setItem(29, item(Material.RED_STAINED_GLASS_PANE, "&cMax -1"));
        inventory.setItem(31, item(Material.CHEST, "&bMax: &f" + entry.getMaxAmount()));
        inventory.setItem(33, item(Material.LIME_STAINED_GLASS_PANE, "&aMax +1"));
        inventory.setItem(34, item(Material.LIME_STAINED_GLASS_PANE, "&aMax +10"));

        inventory.setItem(40, item(Material.ANVIL, "&aReplace Item From Hand",
                "&7Hold new item in your main hand",
                "&eLeft click: replace template item"));

        fillDecorations(inventory);
        player.openInventory(inventory);
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof MenuHolder) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        Inventory top = event.getView().getTopInventory();
        InventoryHolder holder = top.getHolder();
        if (!(holder instanceof MenuHolder menuHolder)) {
            return;
        }

        event.setCancelled(true);

        if (event.getClickedInventory() == null || event.getClickedInventory() != top) {
            return;
        }

        int slot = event.getSlot();
        ClickType click = event.getClick();

        if (menuHolder instanceof MainMenuHolder) {
            handleMainMenuClick(player, slot);
            return;
        }

        if (menuHolder instanceof DungeonListHolder listHolder) {
            handleDungeonListClick(player, listHolder, slot, click);
            return;
        }

        if (menuHolder instanceof DungeonEditorHolder editorHolder) {
            handleDungeonEditorClick(player, editorHolder, slot, click);
            return;
        }

        if (menuHolder instanceof VariationsHolder variationsHolder) {
            handleVariationsClick(player, variationsHolder, slot, click);
            return;
        }

        if (menuHolder instanceof VariantEditorHolder variantHolder) {
            handleVariantEditorClick(player, variantHolder, slot, click);
            return;
        }

        if (menuHolder instanceof EntryEditorHolder entryHolder) {
            handleEntryEditorClick(player, entryHolder, slot, click);
        }
    }

    private void handleMainMenuClick(Player player, int slot) {
        if (slot == 20) {
            openDungeonList(player, false, 1);
            return;
        }
        if (slot == 24) {
            openDungeonList(player, true, 1);
            return;
        }
        if (slot == 31) {
            plugin.reloadConfig();
            repository.reload();
            plugin.refreshRuntimeSettings();
            msg(player, "&aConfigs reloaded.");
            openMainMenu(player);
            return;
        }
        if (slot == 49) {
            player.closeInventory();
        }
    }

    private void handleDungeonListClick(Player player, DungeonListHolder holder, int slot, ClickType click) {
        if (slot == BACK_SLOT) {
            openMainMenu(player);
            return;
        }

        if (slot == PREV_PAGE_SLOT) {
            openDungeonList(player, holder.configuredOnly(), holder.page() - 1);
            return;
        }

        if (slot == NEXT_PAGE_SLOT) {
            openDungeonList(player, holder.configuredOnly(), holder.page() + 1);
            return;
        }

        if (slot == 47) {
            openDungeonList(player, !holder.configuredOnly(), 1);
            return;
        }

        int contentIndex = slotToListIndex(slot);
        if (contentIndex < 0) {
            return;
        }

        int absoluteIndex = ((holder.page() - 1) * LIST_SLOTS.length) + contentIndex;
        if (absoluteIndex < 0 || absoluteIndex >= holder.dungeonIds().size()) {
            return;
        }

        String dungeonId = holder.dungeonIds().get(absoluteIndex);

        if (click.isShiftClick() && click.isRightClick() && repository.hasConfig(dungeonId)) {
            repository.removeConfig(dungeonId);
            repository.save();
            msg(player, "&aRemoved dungeon config: &f" + dungeonId);
            openDungeonList(player, holder.configuredOnly(), holder.page());
            return;
        }

        if (!repository.hasConfig(dungeonId)) {
            repository.getOrCreateConfig(dungeonId);
            repository.save();
            msg(player, "&aCreated config for: &f" + dungeonId);
        }

        openDungeonEditor(player, dungeonId, holder.configuredOnly(), holder.page());
    }

    private void handleDungeonEditorClick(Player player, DungeonEditorHolder holder, int slot, ClickType click) {
        DungeonConfig config = repository.getConfig(holder.dungeonId());
        if (config == null) {
            msg(player, "&cDungeon config not found.");
            openDungeonList(player, holder.returnConfiguredOnly(), holder.returnPage());
            return;
        }

        if (slot == 20) {
            LootMode next = config.getMode() == LootMode.REPLACE ? LootMode.APPEND : LootMode.REPLACE;
            config.setMode(next);
            repository.save();
            openDungeonEditor(player, holder.dungeonId(), holder.returnConfiguredOnly(), holder.returnPage());
            return;
        }

        if (slot == 24) {
            openVariationsMenu(player, holder.dungeonId(), 1, holder.returnConfiguredOnly(), holder.returnPage());
            return;
        }

        if (slot == 31) {
            if (click.isShiftClick() && click.isRightClick()) {
                repository.removeConfig(holder.dungeonId());
                repository.save();
                msg(player, "&aDeleted dungeon config: &f" + holder.dungeonId());
                openDungeonList(player, holder.returnConfiguredOnly(), holder.returnPage());
            } else {
                msg(player, "&7Use &eShift + Right click &7to confirm delete.");
            }
            return;
        }

        if (slot == BACK_SLOT) {
            openDungeonList(player, holder.returnConfiguredOnly(), holder.returnPage());
        }
    }

    private void handleVariationsClick(Player player, VariationsHolder holder, int slot, ClickType click) {
        if (slot == BACK_SLOT) {
            openDungeonEditor(player, holder.dungeonId(), holder.returnConfiguredOnly(), holder.returnPage());
            return;
        }

        if (slot == PREV_PAGE_SLOT) {
            openVariationsMenu(player, holder.dungeonId(), holder.page() - 1,
                    holder.returnConfiguredOnly(), holder.returnPage());
            return;
        }

        if (slot == NEXT_PAGE_SLOT) {
            openVariationsMenu(player, holder.dungeonId(), holder.page() + 1,
                    holder.returnConfiguredOnly(), holder.returnPage());
            return;
        }

        if (slot == 47) {
            DungeonConfig config = repository.getConfig(holder.dungeonId());
            if (config == null) {
                msg(player, "&cDungeon config not found.");
                openDungeonEditor(player, holder.dungeonId(), holder.returnConfiguredOnly(), holder.returnPage());
                return;
            }

            String variantId = nextVariantId(config);
            config.putVariation(variantId, new LootVariant(1.0D));
            repository.save();
            msg(player, "&aCreated variant: &f" + variantId);

            openVariantEditor(player, holder.dungeonId(), variantId, 1,
                    holder.returnConfiguredOnly(), holder.returnPage(), holder.page());
            return;
        }

        int contentIndex = slotToListIndex(slot);
        if (contentIndex < 0) {
            return;
        }

        int absoluteIndex = ((holder.page() - 1) * LIST_SLOTS.length) + contentIndex;
        if (absoluteIndex < 0 || absoluteIndex >= holder.variationIds().size()) {
            return;
        }

        String variantId = holder.variationIds().get(absoluteIndex);
        DungeonConfig config = repository.getConfig(holder.dungeonId());
        if (config == null) {
            msg(player, "&cDungeon config not found.");
            openDungeonEditor(player, holder.dungeonId(), holder.returnConfiguredOnly(), holder.returnPage());
            return;
        }

        if (click.isShiftClick() && click.isRightClick()) {
            if (config.removeVariation(variantId) != null) {
                repository.save();
                msg(player, "&aRemoved variant: &f" + variantId);
            }
            openVariationsMenu(player, holder.dungeonId(), holder.page(),
                    holder.returnConfiguredOnly(), holder.returnPage());
            return;
        }

        openVariantEditor(player, holder.dungeonId(), variantId, 1,
                holder.returnConfiguredOnly(), holder.returnPage(), holder.page());
    }

    private void handleVariantEditorClick(Player player, VariantEditorHolder holder, int slot, ClickType click) {
        LootVariant variant = getVariant(holder.dungeonId(), holder.variantId());
        if (variant == null) {
            msg(player, "&cVariant not found.");
            openVariationsMenu(player, holder.dungeonId(), holder.variationsPage(),
                    holder.returnConfiguredOnly(), holder.returnPage());
            return;
        }

        if (slot == 0 || slot == BACK_SLOT) {
            openVariationsMenu(player, holder.dungeonId(), holder.variationsPage(),
                    holder.returnConfiguredOnly(), holder.returnPage());
            return;
        }

        if (slot == PREV_PAGE_SLOT) {
            openVariantEditor(player, holder.dungeonId(), holder.variantId(), holder.page() - 1,
                    holder.returnConfiguredOnly(), holder.returnPage(), holder.variationsPage());
            return;
        }

        if (slot == NEXT_PAGE_SLOT) {
            openVariantEditor(player, holder.dungeonId(), holder.variantId(), holder.page() + 1,
                    holder.returnConfiguredOnly(), holder.returnPage(), holder.variationsPage());
            return;
        }

        if (slot == 8) {
            if (click.isShiftClick() && click.isRightClick()) {
                DungeonConfig config = repository.getConfig(holder.dungeonId());
                if (config != null && config.removeVariation(holder.variantId()) != null) {
                    repository.save();
                    msg(player, "&aRemoved variant: &f" + holder.variantId());
                }
                openVariationsMenu(player, holder.dungeonId(), holder.variationsPage(),
                        holder.returnConfiguredOnly(), holder.returnPage());
            } else {
                msg(player, "&7Use &eShift + Right click &7to confirm delete.");
            }
            return;
        }

        if (slot == 50) {
            ItemStack hand = player.getInventory().getItemInMainHand();
            if (hand.getType().isAir()) {
                msg(player, "&cHold an item in main hand first.");
                return;
            }

            ItemStack template = hand.clone();
            template.setAmount(1);
            variant.addEntry(new LootEntry(template, 1.0D, 1, 1));
            repository.save();
            msg(player, "&aAdded item: &f" + template.getType());

            int newIndex = variant.getEntries().size() - 1;
            int newPage = 1 + (newIndex / ENTRY_SLOTS.length);
            openVariantEditor(player, holder.dungeonId(), holder.variantId(), newPage,
                    holder.returnConfiguredOnly(), holder.returnPage(), holder.variationsPage());
            return;
        }

        if (slot == 10 || slot == 11 || slot == 12 || slot == 14 || slot == 15 || slot == 16) {
            double delta = switch (slot) {
                case 10 -> -10.0D;
                case 11 -> -1.0D;
                case 12 -> -0.1D;
                case 14 -> 0.1D;
                case 15 -> 1.0D;
                case 16 -> 10.0D;
                default -> 0.0D;
            };
            variant.setWeight(Math.max(0.01D, variant.getWeight() + delta));
            repository.save();
            openVariantEditor(player, holder.dungeonId(), holder.variantId(), holder.page(),
                    holder.returnConfiguredOnly(), holder.returnPage(), holder.variationsPage());
            return;
        }

        int entrySlotIndex = slotToEntryIndex(slot);
        if (entrySlotIndex < 0) {
            return;
        }

        int absoluteEntryIndex = ((holder.page() - 1) * ENTRY_SLOTS.length) + entrySlotIndex;
        if (absoluteEntryIndex < 0 || absoluteEntryIndex >= variant.getEntries().size()) {
            return;
        }

        if (click.isShiftClick() && click.isRightClick()) {
            LootEntry removed = variant.removeEntry(absoluteEntryIndex);
            if (removed != null) {
                repository.save();
                msg(player, "&aRemoved entry: &f" + removed.getItem().getType());
            }
            openVariantEditor(player, holder.dungeonId(), holder.variantId(), holder.page(),
                    holder.returnConfiguredOnly(), holder.returnPage(), holder.variationsPage());
            return;
        }

        openEntryEditor(player, holder.dungeonId(), holder.variantId(), absoluteEntryIndex,
                holder.page(), holder.variationsPage(), holder.returnConfiguredOnly(), holder.returnPage());
    }

    private void handleEntryEditorClick(Player player, EntryEditorHolder holder, int slot, ClickType click) {
        LootEntry entry = getEntry(holder.dungeonId(), holder.variantId(), holder.entryIndex());
        if (entry == null) {
            msg(player, "&cLoot entry not found.");
            openVariantEditor(player, holder.dungeonId(), holder.variantId(), holder.variantPage(),
                    holder.returnConfiguredOnly(), holder.returnPage(), holder.variationsPage());
            return;
        }

        if (slot == 0) {
            openVariantEditor(player, holder.dungeonId(), holder.variantId(), holder.variantPage(),
                    holder.returnConfiguredOnly(), holder.returnPage(), holder.variationsPage());
            return;
        }

        if (slot == 8) {
            if (click.isShiftClick() && click.isRightClick()) {
                LootVariant variant = getVariant(holder.dungeonId(), holder.variantId());
                if (variant != null && variant.removeEntry(holder.entryIndex()) != null) {
                    repository.save();
                    msg(player, "&aEntry deleted.");
                }
                openVariantEditor(player, holder.dungeonId(), holder.variantId(), holder.variantPage(),
                        holder.returnConfiguredOnly(), holder.returnPage(), holder.variationsPage());
            } else {
                msg(player, "&7Use &eShift + Right click &7to confirm delete.");
            }
            return;
        }

        if (slot == 40) {
            ItemStack hand = player.getInventory().getItemInMainHand();
            if (hand.getType().isAir()) {
                msg(player, "&cHold an item in main hand first.");
                return;
            }

            ItemStack template = hand.clone();
            template.setAmount(1);
            entry.setItem(template);
            repository.save();
            openEntryEditor(player, holder.dungeonId(), holder.variantId(), holder.entryIndex(),
                    holder.variantPage(), holder.variationsPage(), holder.returnConfiguredOnly(), holder.returnPage());
            return;
        }

        if (slot == 10 || slot == 11 || slot == 15 || slot == 16) {
            double delta = switch (slot) {
                case 10 -> -0.10D;
                case 11 -> -0.01D;
                case 15 -> 0.01D;
                case 16 -> 0.10D;
                default -> 0.0D;
            };
            entry.setChance(clamp(entry.getChance() + delta, 0.0D, 1.0D));
            repository.save();
            openEntryEditor(player, holder.dungeonId(), holder.variantId(), holder.entryIndex(),
                    holder.variantPage(), holder.variationsPage(), holder.returnConfiguredOnly(), holder.returnPage());
            return;
        }

        if (slot == 19 || slot == 20 || slot == 24 || slot == 25) {
            int delta = switch (slot) {
                case 19 -> -10;
                case 20 -> -1;
                case 24 -> 1;
                case 25 -> 10;
                default -> 0;
            };
            int newMin = Math.max(1, entry.getMinAmount() + delta);
            entry.setMinAmount(newMin);
            repository.save();
            openEntryEditor(player, holder.dungeonId(), holder.variantId(), holder.entryIndex(),
                    holder.variantPage(), holder.variationsPage(), holder.returnConfiguredOnly(), holder.returnPage());
            return;
        }

        if (slot == 28 || slot == 29 || slot == 33 || slot == 34) {
            int delta = switch (slot) {
                case 28 -> -10;
                case 29 -> -1;
                case 33 -> 1;
                case 34 -> 10;
                default -> 0;
            };

            int nextMax = Math.max(entry.getMinAmount(), entry.getMaxAmount() + delta);
            entry.setMaxAmount(nextMax);
            repository.save();
            openEntryEditor(player, holder.dungeonId(), holder.variantId(), holder.entryIndex(),
                    holder.variantPage(), holder.variationsPage(), holder.returnConfiguredOnly(), holder.returnPage());
        }
    }

    private LootVariant getVariant(String dungeonId, String variantId) {
        DungeonConfig config = repository.getConfig(dungeonId);
        if (config == null) {
            return null;
        }
        return config.getVariation(repository.normalizeVariantId(variantId));
    }

    private LootEntry getEntry(String dungeonId, String variantId, int index) {
        LootVariant variant = getVariant(dungeonId, variantId);
        if (variant == null) {
            return null;
        }

        List<LootEntry> entries = variant.getEntries();
        if (index < 0 || index >= entries.size()) {
            return null;
        }

        return entries.get(index);
    }

    private String nextVariantId(DungeonConfig config) {
        int index = 1;
        while (config.getVariation("variant_" + index) != null) {
            index++;
        }
        return "variant_" + index;
    }

    private ItemStack entryDisplayItem(LootEntry entry, int index) {
        ItemStack display = entry.getItem() == null ? new ItemStack(Material.BARRIER) : entry.getItem().clone();
        if (display.getType().isAir()) {
            display = new ItemStack(Material.BARRIER);
        }
        Material displayType = display.getType();

        ItemMeta meta = display.getItemMeta();
        if (meta != null) {
            List<String> lore = new ArrayList<>();
            if (meta.hasLore() && meta.getLore() != null) {
                lore.addAll(meta.getLore());
            }

            if (!lore.isEmpty()) {
                lore.add(color("&8----------------"));
            }

            lore.add(color("&7Entry: &f#" + (index + 1)));
            lore.add(color("&7Chance: &f" + formatPercent(entry.getChance())));
            lore.add(color("&7Min: &f" + entry.getMinAmount()));
            lore.add(color("&7Max: &f" + entry.getMaxAmount()));
            lore.add(color("&eLeft click: edit"));
            lore.add(color("&6Shift + Right: delete"));

            meta.setLore(lore);
            if (!meta.hasDisplayName()) {
                meta.setDisplayName(color("&f" + displayType.name()));
            }
            display.setItemMeta(meta);
        }

        display.setAmount(Math.max(1, Math.min(entry.getMinAmount(), display.getMaxStackSize())));
        return display;
    }

    private Inventory createInventory(MenuHolder holder, int size, String title) {
        Inventory inventory = Bukkit.createInventory(holder, size, color(title));
        holder.inventory = inventory;
        return inventory;
    }

    private ItemStack item(Material material, String name, String... loreLines) {
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(color(name));
            if (loreLines != null && loreLines.length > 0) {
                List<String> lore = new ArrayList<>();
                for (String line : loreLines) {
                    lore.add(color(line));
                }
                meta.setLore(lore);
            }
            stack.setItemMeta(meta);
        }
        return stack;
    }

    private void fillDecorations(Inventory inventory) {
        ItemStack filler = item(Material.GRAY_STAINED_GLASS_PANE, "&0 ");
        for (int i = 0; i < inventory.getSize(); i++) {
            if (inventory.getItem(i) == null) {
                inventory.setItem(i, filler);
            }
        }
    }

    private int slotToListIndex(int slot) {
        for (int i = 0; i < LIST_SLOTS.length; i++) {
            if (LIST_SLOTS[i] == slot) {
                return i;
            }
        }
        return -1;
    }

    private int slotToEntryIndex(int slot) {
        for (int i = 0; i < ENTRY_SLOTS.length; i++) {
            if (ENTRY_SLOTS[i] == slot) {
                return i;
            }
        }
        return -1;
    }

    private int clampPage(int requestedPage, int maxPage) {
        if (requestedPage < 1) {
            return 1;
        }
        return Math.min(requestedPage, Math.max(1, maxPage));
    }

    private double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    private String formatPercent(double chance) {
        return decimalFormat.format(chance * 100.0D) + "%";
    }

    private String formatDouble(double value) {
        return decimalFormat.format(value);
    }

    private void msg(Player player, String text) {
        player.sendMessage(color(plugin.getChatPrefix() + text));
    }

    private String color(String text) {
        return ChatColor.translateAlternateColorCodes('&', text);
    }

    private static int[] createRange(int fromInclusive, int toInclusive) {
        int[] result = new int[(toInclusive - fromInclusive) + 1];
        int cursor = 0;
        for (int i = fromInclusive; i <= toInclusive; i++) {
            result[cursor++] = i;
        }
        return result;
    }

    private abstract static class MenuHolder implements InventoryHolder {
        private Inventory inventory;

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }

    private static class MainMenuHolder extends MenuHolder {
    }

    private static class DungeonListHolder extends MenuHolder {
        private final boolean configuredOnly;
        private final int page;
        private final List<String> dungeonIds;

        private DungeonListHolder(boolean configuredOnly, int page, List<String> dungeonIds) {
            this.configuredOnly = configuredOnly;
            this.page = page;
            this.dungeonIds = dungeonIds;
        }

        public boolean configuredOnly() {
            return configuredOnly;
        }

        public int page() {
            return page;
        }

        public List<String> dungeonIds() {
            return dungeonIds;
        }
    }

    private static class DungeonEditorHolder extends MenuHolder {
        private final String dungeonId;
        private final boolean returnConfiguredOnly;
        private final int returnPage;

        private DungeonEditorHolder(String dungeonId, boolean returnConfiguredOnly, int returnPage) {
            this.dungeonId = dungeonId;
            this.returnConfiguredOnly = returnConfiguredOnly;
            this.returnPage = returnPage;
        }

        public String dungeonId() {
            return dungeonId;
        }

        public boolean returnConfiguredOnly() {
            return returnConfiguredOnly;
        }

        public int returnPage() {
            return returnPage;
        }
    }

    private static class VariationsHolder extends MenuHolder {
        private final String dungeonId;
        private final int page;
        private final List<String> variationIds;
        private final boolean returnConfiguredOnly;
        private final int returnPage;

        private VariationsHolder(String dungeonId, int page, List<String> variationIds,
                                 boolean returnConfiguredOnly, int returnPage) {
            this.dungeonId = dungeonId;
            this.page = page;
            this.variationIds = variationIds;
            this.returnConfiguredOnly = returnConfiguredOnly;
            this.returnPage = returnPage;
        }

        public String dungeonId() {
            return dungeonId;
        }

        public int page() {
            return page;
        }

        public List<String> variationIds() {
            return variationIds;
        }

        public boolean returnConfiguredOnly() {
            return returnConfiguredOnly;
        }

        public int returnPage() {
            return returnPage;
        }
    }

    private static class VariantEditorHolder extends MenuHolder {
        private final String dungeonId;
        private final String variantId;
        private final int page;
        private final int variationsPage;
        private final boolean returnConfiguredOnly;
        private final int returnPage;

        private VariantEditorHolder(String dungeonId, String variantId, int page, int variationsPage,
                                    boolean returnConfiguredOnly, int returnPage) {
            this.dungeonId = dungeonId;
            this.variantId = variantId;
            this.page = page;
            this.variationsPage = variationsPage;
            this.returnConfiguredOnly = returnConfiguredOnly;
            this.returnPage = returnPage;
        }

        public String dungeonId() {
            return dungeonId;
        }

        public String variantId() {
            return variantId;
        }

        public int page() {
            return page;
        }

        public int variationsPage() {
            return variationsPage;
        }

        public boolean returnConfiguredOnly() {
            return returnConfiguredOnly;
        }

        public int returnPage() {
            return returnPage;
        }
    }

    private static class EntryEditorHolder extends MenuHolder {
        private final String dungeonId;
        private final String variantId;
        private final int entryIndex;
        private final int variantPage;
        private final int variationsPage;
        private final boolean returnConfiguredOnly;
        private final int returnPage;

        private EntryEditorHolder(String dungeonId, String variantId, int entryIndex,
                                  int variantPage, int variationsPage,
                                  boolean returnConfiguredOnly, int returnPage) {
            this.dungeonId = dungeonId;
            this.variantId = variantId;
            this.entryIndex = entryIndex;
            this.variantPage = variantPage;
            this.variationsPage = variationsPage;
            this.returnConfiguredOnly = returnConfiguredOnly;
            this.returnPage = returnPage;
        }

        public String dungeonId() {
            return dungeonId;
        }

        public String variantId() {
            return variantId;
        }

        public int entryIndex() {
            return entryIndex;
        }

        public int variantPage() {
            return variantPage;
        }

        public int variationsPage() {
            return variationsPage;
        }

        public boolean returnConfiguredOnly() {
            return returnConfiguredOnly;
        }

        public int returnPage() {
            return returnPage;
        }
    }
}
