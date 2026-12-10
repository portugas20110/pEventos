package com.exemplo.peventos.gui.submenu;

import com.exemplo.peventos.PEventos;
import com.exemplo.peventos.gui.BaseMenu;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

public final class SpawnMenu extends BaseMenu {

    private static final int DEFINIR = 11;
    private static final int PUXAR = 15;
    private static final int BACK = 22;

    public SpawnMenu(PEventos plugin) {
        super(plugin, "spawn", 27);
    }

    @Override
    public void build() {
        inventory.clear();
        inventory.setItem(DEFINIR, icon("spawn.definir"));
        inventory.setItem(PUXAR, icon("spawn.puxar"));
        inventory.setItem(BACK, icon("voltar"));
        frame();
    }

    @Override
    public void handleClick(Player player, int slot, ClickType click, ItemStack cursor) {
        if (!allowed(player, "eventos.gerir")) return;
        switch (slot) {
            case DEFINIR -> {
                plugin.state().setSpawn(player.getLocation());
                plugin.messages().send(player, "spawn-definido");
                plugin.refreshMenus();
                player.closeInventory();
            }
            case PUXAR -> {
                plugin.players().teleportAllToSpawn(player);
                player.closeInventory();
            }
            case BACK -> new PlayersMenu(plugin).open(player);
            default -> { }
        }
    }
}
