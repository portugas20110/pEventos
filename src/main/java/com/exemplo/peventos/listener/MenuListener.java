package com.exemplo.peventos.listener;

import com.exemplo.peventos.PEventos;
import com.exemplo.peventos.gui.BaseMenu;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;





public final class MenuListener implements Listener {

    private final PEventos plugin;

    public MenuListener(PEventos plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        Inventory top = event.getInventory();
        BaseMenu menu = plugin.menuOf(top);
        if (menu == null) return;                       
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (event.getClickedInventory() != top) return; 
        menu.handleClick(player, event.getRawSlot(), event.getClick(), event.getCursor());
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (plugin.menuOf(event.getInventory()) == null) return;
        int size = event.getInventory().getSize();
        for (int slot : event.getRawSlots()) {
            if (slot < size) {
                event.setCancelled(true);
                return;
            }
        }
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        plugin.unregisterMenu(event.getInventory());
    }
}
