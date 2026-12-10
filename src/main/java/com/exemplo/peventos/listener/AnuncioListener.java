package com.exemplo.peventos.listener;

import com.exemplo.peventos.PEventos;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;


public final class AnuncioListener implements Listener {

    private final PEventos plugin;

    public AnuncioListener(PEventos plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        if (!plugin.anuncio().isWaiting(player.getUniqueId())) return;
        event.setCancelled(true);
        String message = event.getMessage();
        Bukkit.getScheduler().runTask(plugin, () -> plugin.anuncio().handleChat(player, message));
    }
}
