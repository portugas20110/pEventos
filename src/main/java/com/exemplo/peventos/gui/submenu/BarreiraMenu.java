package com.exemplo.peventos.gui.submenu;

import com.exemplo.peventos.PEventos;
import com.exemplo.peventos.gui.BaseMenu;
import com.exemplo.peventos.manager.BarreiraManager;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

public final class BarreiraMenu extends BaseMenu {

    private static final int DEFINE = 11;
    private static final int INFO = 13;
    private static final int RESTORE = 15;
    private static final int SHRINK = 20;
    private static final int GROW = 22;
    private static final int AUTO = 24;
    private static final int CONFIG = 30;
    private static final int RESET = 32;
    private static final int BACK = 40;

    public BarreiraMenu(PEventos plugin) {
        super(plugin, "barreira", 45);
    }

    @Override
    public void build() {
        inventory.clear();
        BarreiraManager b = plugin.barreira();
        var menus = plugin.menus();
        String amount = String.valueOf(b.getAmount());
        String interval = BarreiraManager.format(b.getInterval());
        String autoText = menus.text(b.isAuto() ? "barreira-auto-ligada" : "barreira-auto-desligada");
        String size = b.currentSizeText() == null ? menus.text("barreira-sem") : b.currentSizeText();
        String backup = menus.text(b.hasBackup() ? "definido" : "nao-definido");

        inventory.setItem(DEFINE, icon("barreira.definir", "tamanho",
                BarreiraManager.num(b.getInitial()), "mundo", b.world().getName()));
        inventory.setItem(INFO, icon("barreira.info", "tamanho", size,
                "mundo", b.world().getName(), "estado", autoText, "backup", backup));
        inventory.setItem(RESTORE, icon("barreira.restaurar", "estado", backup));
        inventory.setItem(SHRINK, icon("barreira.diminuir", "blocos", amount));
        inventory.setItem(GROW, icon("barreira.aumentar", "blocos", amount));
        inventory.setItem(AUTO, icon("barreira.auto", "estado", autoText,
                "blocos", amount, "tempo", interval));
        inventory.setItem(CONFIG, icon("barreira.configurar"));
        inventory.setItem(RESET, icon("barreira.resetar"));
        inventory.setItem(BACK, icon("voltar"));
        frame();
    }

    @Override
    public void handleClick(Player player, int slot, ClickType click, ItemStack cursor) {
        if (slot == BACK) {
            back(player);
            return;
        }
        if (!allowed(player, "eventos.barreira")) return;
        BarreiraManager b = plugin.barreira();
        boolean shift = click.isShiftClick();
        switch (slot) {
            case DEFINE -> b.define(player);
            case CONFIG -> new BarreiraConfigMenu(plugin).open(player);
            case SHRINK -> b.change(player, -(long) b.getAmount() * (shift ? 10 : 1));
            case GROW -> b.change(player, (long) b.getAmount() * (shift ? 10 : 1));
            case AUTO -> {
                if (b.isAuto()) b.stopAuto(player); else b.startAuto(player);
            }
            case RESET -> {
                if (!shift) {
                    plugin.messages().send(player, "barreira-resetar-confirmar");
                    return;
                }
                b.reset(player);
            }
            case RESTORE -> b.restoreBackup(player);
            default -> { }
        }
        plugin.refreshMenus();
    }
}
