package com.exemplo.peventos.listener;

import com.exemplo.peventos.PEventos;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.event.player.PlayerTeleportEvent;

public class EntradaMundoListener implements Listener {

    private final PEventos plugin;

    public EntradaMundoListener(PEventos plugin) {
        this.plugin = plugin;
    }

    private boolean ehMundoEvento(World world) {
        return plugin.entrada().isEventWorld(world);
    }

    private void avisar(Player player) {
        plugin.messages().send(player, "entrada-mundo-negada");
    }

    private void mandarParaForaDoEvento(Player player) {
        Location destino = plugin.entrada().outsideWorldSpawn();
        if (destino != null) player.teleport(destino);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void aoTeleportar(PlayerTeleportEvent event) {
        Location to = event.getTo();
        if (to == null || !ehMundoEvento(to.getWorld())) return;
        if (ehMundoEvento(event.getFrom().getWorld())) return;
        if (!plugin.entrada().canEnter(event.getPlayer())) {
            event.setCancelled(true);
            avisar(event.getPlayer());
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void aoUsarPortal(PlayerPortalEvent event) {
        Location to = event.getTo();
        if (to == null || !ehMundoEvento(to.getWorld())) return;
        if (!plugin.entrada().canEnter(event.getPlayer())) {
            event.setCancelled(true);
            avisar(event.getPlayer());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void aoMudarDeMundo(PlayerChangedWorldEvent event) {
        Player player = event.getPlayer();
        if (ehMundoEvento(player.getWorld()) && !plugin.entrada().canEnter(player)) {
            avisar(player);
            mandarParaForaDoEvento(player);
        }
    }

    @EventHandler
    public void aoEntrarNoServidor(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        plugin.state().limparSaidaEvento(player.getUniqueId());
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!player.isOnline() || !ehMundoEvento(player.getWorld())) return;
            if (!plugin.entrada().canEnter(player)) {
                avisar(player);
                mandarParaForaDoEvento(player);
            }
        }, 5L);
    }
}
