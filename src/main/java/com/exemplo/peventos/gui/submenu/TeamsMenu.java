package com.exemplo.peventos.gui.submenu;

import com.exemplo.peventos.PEventos;
import com.exemplo.peventos.gui.BaseMenu;
import com.exemplo.peventos.model.EventoTeam;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;


public final class TeamsMenu extends BaseMenu {

    
    private static final int ACTIVATE = 11;
    private static final int SHUFFLE = 13;
    private static final int DEACTIVATE = 15;
    private static final int INFO = 22;
    private static final int BACK = 31;

    public TeamsMenu(PEventos plugin) {
        super(plugin, "times", 36);
    }

    @Override
    public void build() {
        inventory.clear();
        boolean active = plugin.teams().isActive();
        String estado = plugin.menus().text(active ? "times-ativos" : "times-inativos");
        inventory.setItem(ACTIVATE, icon("times.ativar", "estado", estado));
        inventory.setItem(SHUFFLE, icon("times.sortear"));
        inventory.setItem(DEACTIVATE, icon("times.desativar", "estado", estado));
        inventory.setItem(INFO, icon("times.info",
                "azul", String.valueOf(plugin.teams().getCount(EventoTeam.AZUL)),
                "vermelho", String.valueOf(plugin.teams().getCount(EventoTeam.VERMELHO)),
                "estado", estado));
        inventory.setItem(BACK, icon("voltar"));
        frame();
    }

    @Override
    public void handleClick(Player player, int slot, ClickType click, ItemStack cursor) {
        switch (slot) {
            case ACTIVATE -> {
                if (!allowed(player, "eventos.times")) return;
                plugin.teams().activate(player);
                plugin.refreshMenus();
            }
            case SHUFFLE -> {
                if (!allowed(player, "eventos.times")) return;
                plugin.teams().reshuffle(player);
                plugin.refreshMenus();
            }
            case DEACTIVATE -> {
                if (!allowed(player, "eventos.times")) return;
                plugin.teams().deactivate(player);
                plugin.refreshMenus();
            }
            case BACK -> back(player);
            default -> { }
        }
    }
}
