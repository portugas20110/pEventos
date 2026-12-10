package com.exemplo.peventos.gui.submenu;

import com.exemplo.peventos.PEventos;
import com.exemplo.peventos.gui.BaseMenu;
import com.exemplo.peventos.manager.ModoManager;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

public final class ModosMenu extends BaseMenu {

    private static final int PILARES = 22;
    private static final int BACK = 40;

    public ModosMenu(PEventos plugin) {
        super(plugin, "modos", 45);
    }

    @Override
    public void build() {
        inventory.clear();
        var menus = plugin.menus();
        ModoManager modo = plugin.modo();
        String estado = menus.text(modo.isPilaresActive() ? "modo-ativo" : "modo-inativo");
        inventory.setItem(PILARES, icon("modos.pilares",
                "estado", estado,
                "mundo", modo.pilaresWorldDisplay()));
        inventory.setItem(BACK, icon("voltar"));
        frame();
    }

    @Override
    public void handleClick(Player player, int slot, ClickType click, ItemStack cursor) {
        switch (slot) {
            case PILARES -> {
                if (allowed(player, "eventos.modos")) new PilaresMenu(plugin).open(player);
            }
            case BACK -> back(player);
            default -> { }
        }
    }
}
