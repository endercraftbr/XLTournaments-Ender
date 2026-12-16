/*
 * XLTournaments Plugin
 * Copyright (2) 2023 Zithium Studios
 */

package net.zithium.tournaments.menu.menus;

import dev.triumphteam.gui.guis.Gui;
import dev.triumphteam.gui.guis.GuiItem;
import dev.triumphteam.gui.guis.PaginatedGui;
import net.kyori.adventure.text.Component;
import net.zithium.library.items.ItemStackBuilder;
import net.zithium.tournaments.utility.ColorUtil;
import net.zithium.tournaments.XLTournamentsPlugin;
import net.zithium.tournaments.tournament.Tournament;
import net.zithium.tournaments.tournament.TournamentManager;
import net.zithium.tournaments.tournament.TournamentStatus;
import net.zithium.tournaments.utility.GuiUtils;
import net.zithium.tournaments.utility.TextUtil;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

import java.util.Optional;

public class TournamentGUI {

    private final XLTournamentsPlugin plugin;

    private final FileConfiguration config;

    private final boolean ENABLE_PAGE_ITEMS;
    private final boolean HIDE_COMPLETED_TOURNAMENTS;
    private final String GUI_TITLE;
    private final int GUI_ROWS;

    private final ConfigurationSection FILLER_ITEMS_SECTION;

    public TournamentGUI(XLTournamentsPlugin plugin) {
        this.plugin = plugin;
        this.config = plugin.getMenuFile().getConfig();

        // Configuration Values
        this.ENABLE_PAGE_ITEMS = config.getBoolean("page_items.enabled", true);
        this.HIDE_COMPLETED_TOURNAMENTS = config.getBoolean("hide_completed_tournaments", false);
        this.GUI_TITLE = config.getString("title", "&lTOURNAMENTS");
        this.GUI_ROWS = config.getInt("rows", 3);
        this.FILLER_ITEMS_SECTION = config.getConfigurationSection("filler_items");
    }

    public void openInventory(Player player) {

        Component COMPONENT_TITLE = ColorUtil.componentColor(GUI_TITLE);

        PaginatedGui gui = Gui.paginated()
                .title(COMPONENT_TITLE)
                .rows(GUI_ROWS)
                .create();


        gui.setDefaultClickAction(event -> event.setCancelled(true));

        GuiUtils.setFillerItems(gui, FILLER_ITEMS_SECTION);


        {// Tournament items
            TournamentManager tournamentManager = plugin.getTournamentManager();
            ConfigurationSection section = config.getConfigurationSection("tournament_items");
            if (section != null) {
                for (String entry : section.getKeys(false)) {
                    Optional<Tournament> optionalTournament = tournamentManager.getTournament(entry);
                    if (optionalTournament.isEmpty()) continue;
                    Tournament tournament = optionalTournament.get();

                    // Not displaying tournaments in the menu if they are not running.
                    if (HIDE_COMPLETED_TOURNAMENTS) {
                        if (tournament.getStatus() == TournamentStatus.ENDED) {
                            continue;
                        }
                    }

                    ItemStackBuilder builder = null;
                    TournamentStatus status = tournament.getStatus();
                    if (status == TournamentStatus.ACTIVE) {
                        builder = ItemStackBuilder.getItemStack(config.getConfigurationSection(section.getCurrentPath() + "." + entry + ".active"));
                        builder.withLore(TextUtil.setPlaceholders(config.getStringList(section.getCurrentPath() + "." + entry + ".active.lore"), player.getUniqueId(), tournament));
                    } else if (status == TournamentStatus.WAITING) {
                        builder = ItemStackBuilder.getItemStack(config.getConfigurationSection(section.getCurrentPath() + "." + entry + ".waiting"));
                        builder.withLore(TextUtil.setPlaceholders(config.getStringList(section.getCurrentPath() + "." + entry + ".waiting.lore"), player.getUniqueId(), tournament));
                    } else if (status == TournamentStatus.ENDED) {
                        builder = ItemStackBuilder.getItemStack(config.getConfigurationSection(section.getCurrentPath() + "." + entry + ".ended"));
                        builder.withLore(TextUtil.setPlaceholders(config.getStringList(section.getCurrentPath() + "." + entry + ".ended.lore"), player.getUniqueId(), tournament));
                    }

                    GuiItem guiItem = new GuiItem(builder.build());
                    guiItem.setAction(event ->
                            plugin.getMenuManager().getLeaderboardGui().openInventory(player, tournament)
                    );

                    gui.addItem(guiItem);

                    // Adding the next & previous page items.
                    addPageItems(gui);

                }
            }
        }
        gui.open(player);

    }

    private void addPageItems(PaginatedGui gui) {
        // Making sure they are enabled in the config before adding them.
        if (ENABLE_PAGE_ITEMS) {
            GuiItem nextPage = new GuiItem(ItemStackBuilder.getItemStack(config.getConfigurationSection("page_items.next_page")).build());
            nextPage.setAction(event -> gui.next());
            gui.setItem(config.getInt("page_items.next_page.slot"), nextPage);

            GuiItem previousPage = new GuiItem(ItemStackBuilder.getItemStack(config.getConfigurationSection("page_items.previous_page")).build());
            previousPage.setAction(event -> gui.previous());
            gui.setItem(config.getInt("page_items.previous_page.slot"), previousPage);
        }
    }

}
