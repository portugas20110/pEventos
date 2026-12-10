package com.exemplo.peventos.gui.submenu;

import com.exemplo.peventos.PEventos;
import com.exemplo.peventos.gui.BaseMenu;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;









public final class UtilidadesMenu extends BaseMenu {

    private static final int HIDE_ALL = 11;
    private static final int LOCATOR = 13;
    private static final int WHITELIST = 15;
    private static final int CLEAN = 29;
    private static final int BACK = 31;

    public UtilidadesMenu(PEventos plugin) {
        super(plugin, "utilidades", 36);
    }

    @Override
    public void build() {
        inventory.clear();
        var menus = plugin.menus();
        boolean hideAll = plugin.visibilidade().isHideAll();
        Boolean locator = plugin.visibilidade().locatorBar();

        inventory.setItem(HIDE_ALL, icon("utilidades.esconder-todos", "estado", stateText(hideAll)));
        inventory.setItem(LOCATOR, icon("utilidades.barra", "estado",
                locator == null ? menus.text("barra-indisponivel") : stateText(locator)));
        inventory.setItem(WHITELIST, icon("utilidades.whitelist", "quantidade",
                String.valueOf(plugin.state().tempWhitelist().size())));
        inventory.setItem(CLEAN, icon("utilidades.entidades"));
        inventory.setItem(BACK, icon("voltar"));

        inventory.setItem(HIDE_ALL + 9, glass(hideAll));
        if (locator != null) inventory.setItem(LOCATOR + 9, glass(locator));

        frame();
    }

    private ItemStack glass(boolean on) {
        Material material = plugin.menus().decoration(on ? "ativado" : "desativado");
        return build(material, stateText(on), null);
    }

    @Override
    public void handleClick(Player player, int slot, ClickType click, ItemStack cursor) {
        if (slot == BACK) {
            back(player);
            return;
        }
        if (slot == WHITELIST) {
            if (allowed(player, "eventos.entrada")) new WhitelistMenu(plugin, null, 0).open(player);
            return;
        }
        if (!allowed(player, "eventos.utilidades")) return;
        var vis = plugin.visibilidade();
        switch (slot) {
            case HIDE_ALL, HIDE_ALL + 9 -> {
                boolean now = !vis.isHideAll();
                vis.setHideAll(now);
                plugin.messages().broadcast(now ? "esconder-todos-ligado" : "esconder-todos-desligado");
            }

            case LOCATOR, LOCATOR + 9 -> {
                if (plugin.entrada().eventWorld() == null) {
                    plugin.messages().send(player, "entrada-sem-mundo");
                    break;
                }
                Boolean current = vis.locatorBar();
                if (current == null || !vis.setLocatorBar(!current)) {
                    plugin.messages().send(player, "barra-indisponivel");
                } else {
                    plugin.messages().send(player, !current ? "barra-ligada" : "barra-desligada");
                }
            }

            case CLEAN -> {
                if (plugin.entrada().eventWorld() == null) {
                    plugin.messages().send(player, "entrada-sem-mundo");
                    break;
                }
                if (click == ClickType.LEFT) {
                    plugin.messages().send(player, "limpeza-evento",
                            "quantidade", String.valueOf(plugin.limpeza().cleanTracked()));
                } else if (click == ClickType.SHIFT_LEFT) {
                    plugin.messages().send(player, "limpeza-todos",
                            "quantidade", String.valueOf(plugin.limpeza().cleanAllMobs()));
                } else if (click == ClickType.SHIFT_RIGHT) {
                    plugin.messages().send(player, "limpeza-itens",
                            "quantidade", String.valueOf(plugin.limpeza().cleanItems()));
                }
            }
            default -> { }
        }
        plugin.refreshMenus();
    }
}
