package com.exemplo.peventos.gui.submenu;

import com.exemplo.peventos.PEventos;
import com.exemplo.peventos.gui.BaseMenu;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;





public final class ReviveMenu extends BaseMenu {

    private static final int PER_PAGE = 45;
    private static final int BACK = 45;
    private static final int PREV = 46;
    private static final int CLEAR_FILTER = 48;
    private static final int SEARCH = 49;
    private static final int ALL = 50;
    private static final int NEXT = 52;

    private record Entry(UUID uuid, String name) { }

    private final String filter;
    private int page;

    public ReviveMenu(PEventos plugin, String filter, int page) {
        super(plugin, "reviver", 54);
        this.filter = filter;
        this.page = page;
    }

    private List<Entry> entries() {
        List<Entry> list = new ArrayList<>();
        for (Player online : Bukkit.getOnlinePlayers()) {
            if (!plugin.entrada().isEventWorld(online.getWorld())) continue;
            if (plugin.players().isEliminated(online.getUniqueId())) continue;
            list.add(new Entry(online.getUniqueId(), online.getName()));
        }
        if (filter != null) {
            String needle = filter.toLowerCase(Locale.ROOT);
            list.removeIf(e -> !e.name().toLowerCase(Locale.ROOT).contains(needle));
        }
        list.sort(Comparator.comparing(e -> e.name().toLowerCase(Locale.ROOT)));
        return list;
    }

    private int pages(int total) {
        return Math.max(1, (total + PER_PAGE - 1) / PER_PAGE);
    }

    @Override
    public void build() {
        inventory.clear();
        var menus = plugin.menus();
        List<Entry> list = entries();
        int pages = pages(list.size());
        if (page >= pages) page = pages - 1;
        if (page < 0) page = 0;

        for (int i = 0; i < PER_PAGE; i++) {
            int index = page * PER_PAGE + i;
            if (index >= list.size()) break;
            Entry entry = list.get(index);
            ItemStack item = icon(Material.PLAYER_HEAD, "reviver.jogador",
                    "jogador", entry.name(),
                    "estado", menus.text("revive-vivo"),
                    "revives", String.valueOf(plugin.state().getReviveCount(entry.uuid())));
            ItemMeta meta = item.getItemMeta();
            if (meta instanceof SkullMeta skull) {
                skull.setOwningPlayer(Bukkit.getOfflinePlayer(entry.uuid()));
                item.setItemMeta(skull);
            }
            inventory.setItem(i, item);
        }

        String p = String.valueOf(page + 1);
        String total = String.valueOf(pages);
        inventory.setItem(BACK, icon("voltar"));
        if (page > 0) inventory.setItem(PREV, icon("reviver.anterior", "pagina", p, "paginas", total));
        if (filter != null) inventory.setItem(CLEAR_FILTER, icon("reviver.limpar"));
        inventory.setItem(SEARCH, icon("reviver.pesquisar",
                "filtro", filter == null ? menus.text("revive-filtro-nenhum") : filter));
        inventory.setItem(ALL, icon("reviver.todos",
                "eliminados", String.valueOf(plugin.players().eliminatedNames().size())));
        if (page < pages - 1) inventory.setItem(NEXT, icon("reviver.proximo", "pagina", p, "paginas", total));
        bottomBar();
    }

    @Override
    public void handleClick(Player player, int slot, ClickType click, ItemStack cursor) {
        switch (slot) {
            case BACK -> new PlayersMenu(plugin).open(player);
            case PREV -> {
                if (page > 0) {
                    page--;
                    build();
                }
            }
            case NEXT -> {
                page++;
                build();
            }
            case CLEAR_FILTER -> {
                if (filter != null) new ReviveMenu(plugin, null, 0).open(player);
            }
            case SEARCH -> {
                if (!allowed(player, "eventos.gerir")) return;
                player.closeInventory();
                plugin.messages().send(player, "revive-digite-nick");
                plugin.pesquisa().start(player, text -> {
                    if (text == null) {
                        Bukkit.getScheduler().runTask(plugin, () -> new ReviveMenu(plugin, null, 0).open(player));
                        return;
                    }
                    plugin.players().reviveByName(player, text);
                    Bukkit.getScheduler().runTask(plugin, () -> new ReviveMenu(plugin, null, 0).open(player));
                });
            }
            case ALL -> {
                if (!allowed(player, "eventos.gerir")) return;
                if (!click.isShiftClick()) {
                    plugin.messages().send(player, "reset-confirmar");
                    return;
                }
                plugin.players().reviveAll(true);
                plugin.refreshMenus();
            }
            default -> { }
        }
    }
}
