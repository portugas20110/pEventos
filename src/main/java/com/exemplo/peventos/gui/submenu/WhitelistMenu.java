package com.exemplo.peventos.gui.submenu;

import com.exemplo.peventos.PEventos;
import com.exemplo.peventos.gui.BaseMenu;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;





public final class WhitelistMenu extends BaseMenu {

    private static final int PER_PAGE = 45;
    private static final int BACK = 45;
    private static final int PREV = 46;
    private static final int ENTRY = 47;
    private static final int CLEAR_FILTER = 48;
    private static final int SEARCH = 49;
    private static final int CLEAR_TEMP = 50;
    private static final int NEXT = 52;

    private final String filter;
    private int page;

    public WhitelistMenu(PEventos plugin, String filter, int page) {
        super(plugin, "whitelist", 54);
        this.filter = filter;
        this.page = page;
    }

    private List<OfflinePlayer> entries() {
        Map<UUID, OfflinePlayer> map = new LinkedHashMap<>();
        for (UUID uuid : plugin.state().tempWhitelist()) {
            OfflinePlayer p = Bukkit.getOfflinePlayer(uuid);
            if (p == null) continue;
            String name = p.getName();
            if (name == null || name.isBlank()) continue;
            if (filter != null && !name.toLowerCase(Locale.ROOT).contains(filter.toLowerCase(Locale.ROOT))) continue;
            map.put(uuid, p);
        }
        List<OfflinePlayer> list = new ArrayList<>(map.values());
        list.sort(Comparator.comparing((OfflinePlayer p) -> !p.isOnline())
                .thenComparing(p -> p.getName() == null ? "" : p.getName().toLowerCase(Locale.ROOT)));
        return list;
    }

    @Override
    public void build() {
        inventory.clear();
        var menus = plugin.menus();
        List<OfflinePlayer> list = entries();
        int pages = Math.max(1, (list.size() + PER_PAGE - 1) / PER_PAGE);
        if (page >= pages) page = pages - 1;
        if (page < 0) page = 0;

        for (int i = 0; i < PER_PAGE; i++) {
            int index = page * PER_PAGE + i;
            if (index >= list.size()) break;
            OfflinePlayer p = list.get(index);
            inventory.setItem(i, head(p, "whitelist.jogador",
                    "jogador", p.getName(),
                    "estado", menus.text("wl-permitido"),
                    "origem", menus.text("wl-temporario"),
                    "online", menus.text(p.isOnline() ? "wl-online" : "wl-offline")));
        }

        String p = String.valueOf(page + 1);
        String total = String.valueOf(pages);
        inventory.setItem(BACK, icon("voltar"));
        if (page > 0) inventory.setItem(PREV, icon("whitelist.anterior", "pagina", p, "paginas", total));
        inventory.setItem(ENTRY, icon("whitelist.entrada", "estado",
                menus.text(plugin.entrada().isOpen() ? "entrada-aberta" : "entrada-fechada")));
        if (filter != null) inventory.setItem(CLEAR_FILTER, icon("whitelist.limpar-filtro"));
        inventory.setItem(SEARCH, icon("whitelist.pesquisar",
                "filtro", filter == null ? menus.text("revive-filtro-nenhum") : filter));
        inventory.setItem(CLEAR_TEMP, icon("whitelist.limpar-temp",
                "quantidade", String.valueOf(list.size())));
        if (page < pages - 1) inventory.setItem(NEXT, icon("whitelist.proximo", "pagina", p, "paginas", total));
        bottomBar();
    }

    @Override
    public void handleClick(Player player, int slot, ClickType click, ItemStack cursor) {
        switch (slot) {
            case BACK -> new UtilidadesMenu(plugin).open(player);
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
            case ENTRY -> {
                if (!allowed(player, "eventos.entrada")) return;
                if (plugin.entrada().isOpen()) plugin.entrada().close(); else plugin.entrada().open();
                plugin.refreshMenus();
            }
            case CLEAR_FILTER -> {
                if (filter != null) new WhitelistMenu(plugin, null, 0).open(player);
            }
            case SEARCH -> {
                if (!allowed(player, "eventos.entrada")) return;
                player.closeInventory();
                plugin.messages().send(player, "whitelist-digite-nick");
                plugin.pesquisa().start(player, text -> {
                    if (text != null) {
                        OfflinePlayer target = Bukkit.getOfflinePlayer(text);
                        plugin.whitelist().permit(player, target);
                    }
                    Bukkit.getScheduler().runTask(plugin, () -> new WhitelistMenu(plugin, null, 0).open(player));
                });
            }
            case CLEAR_TEMP -> {
                if (!allowed(player, "eventos.entrada")) return;
                if (!click.isShiftClick()) {
                    plugin.messages().send(player, "whitelist-limpar-confirmar");
                    return;
                }
                plugin.whitelist().clearTemp(player);
                plugin.refreshMenus();
            }
            default -> {
                if (slot < 0 || slot >= PER_PAGE) return;
                List<OfflinePlayer> list = entries();
                int index = page * PER_PAGE + slot;
                if (index >= list.size()) return;
                if (!allowed(player, "eventos.entrada")) return;
                if (click.isRightClick()) {
                    OfflinePlayer target = list.get(index);
                    plugin.whitelist().remove(player, target);
                    plugin.refreshMenus();
                }
            }
        }
    }
}
