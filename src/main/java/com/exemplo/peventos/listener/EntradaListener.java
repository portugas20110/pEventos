package com.exemplo.peventos.listener;

import com.exemplo.peventos.PEventos;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.event.player.PlayerTeleportEvent;


public final class EntradaListener implements Listener {

    private final PEventos plugin;

    public EntradaListener(PEventos plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        check(event.getPlayer(), event.getFrom(), event.getTo(), event);
    }

    
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPortal(PlayerPortalEvent event) {
        check(event.getPlayer(), event.getFrom(), event.getTo(), event);
    }

    private void check(Player player, Location from, Location to, Cancellable event) {
        if (to == null || to.getWorld() == null) return;
        if (!plugin.entrada().isEventWorld(to.getWorld())) return;
        if (from != null && to.getWorld().equals(from.getWorld())) return;   
        if (plugin.entrada().canEnter(player)) return;
        event.setCancelled(true);
        plugin.messages().send(player, "entrada-mundo-negada");
    }
}
