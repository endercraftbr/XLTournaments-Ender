/*
 * XLTournaments Plugin
 * Copyright (c) 2023 Zithium Studios
 */

package net.zithium.tournaments.menu.menus;

import dev.triumphteam.gui.guis.Gui;
import dev.triumphteam.gui.guis.GuiItem;
import dev.triumphteam.gui.guis.PaginatedGui;
import net.kyori.adventure.text.Component;
import net.zithium.library.items.ItemStackBuilder;
import net.zithium.tournaments.XLTournamentsPlugin;
import net.zithium.tournaments.tournament.Tournament;
import net.zithium.tournaments.utility.ColorUtil;
import net.zithium.tournaments.utility.GuiUtils;
import net.zithium.tournaments.utility.TextUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

public class LeaderboardGUI {

    private final XLTournamentsPlugin plugin;
    private final FileConfiguration config;

    public LeaderboardGUI(XLTournamentsPlugin plugin) {
        this.plugin = plugin;
        this.config = plugin.getMenuFile().getConfig();
    }

    public void openInventory(Player player, Tournament tournament) {
        ConfigurationSection section = config.getConfigurationSection("leaderboard_menu");
        if (section == null) return;

        String title = section.getString("title", "&l{TOURNAMENT} &7- Leaderboard");
        int rows = section.getInt("rows", 6);

        Component componentTitle = ColorUtil.componentColor(
                TextUtil.setLeaderboardPlaceholders(title, player.getUniqueId(), tournament, 0, null, 0)
        );

        PaginatedGui gui = Gui.paginated()
                .title(componentTitle)
                .rows(rows)
                .create();

        gui.setDefaultClickAction(event -> event.setCancelled(true));

        GuiUtils.setFillerItems(gui, section.getConfigurationSection("filler_items"));

        Map<UUID, Integer> sortedParticipants = tournament.getSortedParticipants();
        ConfigurationSection entrySection = section.getConfigurationSection("entry_item");

        if (sortedParticipants.isEmpty()) {
            addEmptyItem(gui, section);
        } else if (entrySection != null) {
            int position = 1;
            for (Map.Entry<UUID, Integer> entry : sortedParticipants.entrySet()) {
                OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer(entry.getKey());
                int score = entry.getValue();
                ItemStack itemStack = buildEntryItem(entrySection, player.getUniqueId(), tournament, position, offlinePlayer, score);
                gui.addItem(new GuiItem(itemStack));
                position++;
            }
        }

        addBackButton(gui, section, player);
        addPageItems(gui, section);
        gui.open(player);
    }

    private ItemStack buildEntryItem(ConfigurationSection entrySection, UUID viewerUuid, Tournament tournament,
                                     int position, OfflinePlayer entry, int score) {
        ItemStackBuilder builder = ItemStackBuilder.getItemStack(entrySection);
        ItemStack itemStack = builder.build();
        ItemMeta meta = itemStack.getItemMeta();
        if (meta == null) return itemStack;

        if (entrySection.contains("display_name")) {
            meta.setDisplayName(ColorUtil.color(TextUtil.setLeaderboardPlaceholders(
                    entrySection.getString("display_name"), viewerUuid, tournament, position, entry, score
            )));
        }

        if (entrySection.contains("lore")) {
            List<String> lore = TextUtil.setLeaderboardPlaceholders(
                    entrySection.getStringList("lore"), viewerUuid, tournament, position, entry, score
            ).stream().map(ColorUtil::color).collect(Collectors.toList());
            meta.setLore(lore);
        }

        if (itemStack.getType() == Material.PLAYER_HEAD && meta instanceof SkullMeta skullMeta) {
            skullMeta.setOwningPlayer(entry);
            meta = skullMeta;
        }

        if (entry.getUniqueId().equals(viewerUuid)) {
            meta.addEnchant(Enchantment.UNBREAKING, 1, true);
            meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
        }

        itemStack.setItemMeta(meta);
        return itemStack;
    }

    private void addEmptyItem(PaginatedGui gui, ConfigurationSection section) {
        ConfigurationSection emptySection = section.getConfigurationSection("empty_item");
        if (emptySection == null) return;

        GuiItem emptyItem = new GuiItem(ItemStackBuilder.getItemStack(emptySection).build());
        gui.setItem(emptySection.getInt("slot", 22), emptyItem);
    }

    private void addBackButton(PaginatedGui gui, ConfigurationSection section, Player player) {
        ConfigurationSection backSection = section.getConfigurationSection("back_button");
        if (backSection == null) return;

        GuiItem backItem = new GuiItem(ItemStackBuilder.getItemStack(backSection).build());
        backItem.setAction(event -> plugin.getMenuManager().getTournamentGui().openInventory(player));
        gui.setItem(backSection.getInt("slot", 49), backItem);
    }

    private void addPageItems(PaginatedGui gui, ConfigurationSection section) {
        ConfigurationSection pageSection = section.getConfigurationSection("page_items");
        if (pageSection == null || !pageSection.getBoolean("enabled", true)) return;

        GuiItem nextPage = new GuiItem(ItemStackBuilder.getItemStack(pageSection.getConfigurationSection("next_page")).build());
        nextPage.setAction(event -> gui.next());
        gui.setItem(pageSection.getInt("next_page.slot"), nextPage);

        GuiItem previousPage = new GuiItem(ItemStackBuilder.getItemStack(pageSection.getConfigurationSection("previous_page")).build());
        previousPage.setAction(event -> gui.previous());
        gui.setItem(pageSection.getInt("previous_page.slot"), previousPage);
    }

}
