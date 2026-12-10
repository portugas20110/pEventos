package com.exemplo.peventos.listener;

import com.exemplo.peventos.PEventos;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;


public final class EntidadeListener implements Listener {

    private final PEventos plugin;

    public EntidadeListener(PEventos plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSpawn(CreatureSpawnEvent event) {
        if (!plugin.entrada().isEventWorld(event.getLocation().getWorld())) return;

        Set<String> reasons = new HashSet<>();
        for (String reason : plugin.getConfig().getStringList("limpeza.rastrear-motivos")) {
            reasons.add(reason.toUpperCase(Locale.ROOT));
        }
        if (reasons.contains(event.getSpawnReason().name())) {
            plugin.limpeza().track(event.getEntity());
        }
    }
}