package com.exemplo.peventos.manager;

import com.exemplo.peventos.PEventos;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;





public final class PesquisaManager {

    private static final long TIMEOUT_TICKS = 30 * 20L;

    private record Pending(Consumer<String> handler, BukkitTask timeout) { }

    private final PEventos plugin;
    private final Map<UUID, Pending> waiting = new HashMap<>();

    public PesquisaManager(PEventos plugin) {
        this.plugin = plugin;
    }

    public boolean isWaiting(UUID uuid) {
        return waiting.containsKey(uuid);
    }

    public void start(Player player, Consumer<String> handler) {
        cancel(player.getUniqueId());
        player.closeInventory();
        UUID uuid = player.getUniqueId();
        BukkitTask timeout = Bukkit.getScheduler().runTaskLater(plugin, () -> {
            Pending pending = waiting.remove(uuid);
            if (pending == null) return;
            Player online = Bukkit.getPlayer(uuid);
            if (online != null) {
                plugin.messages().send(online, "pesquisa-tempo");
                pending.handler().accept(null);
            }
        }, TIMEOUT_TICKS);
        waiting.put(uuid, new Pending(handler, timeout));
        plugin.messages().send(player, "pesquisa-escreva");
    }

    
    public void handleChat(Player player, String text) {
        Pending pending = waiting.remove(player.getUniqueId());
        if (pending == null) return;
        pending.timeout().cancel();
        String trimmed = text.trim();
        if (trimmed.equalsIgnoreCase("cancelar")) {
            plugin.messages().send(player, "pesquisa-cancelado");
            trimmed = "";
        }
        pending.handler().accept(trimmed.isEmpty() ? null : trimmed);
    }

    public void cancel(UUID uuid) {
        Pending pending = waiting.remove(uuid);
        if (pending != null) pending.timeout().cancel();
    }

    public void cancelAll() {
        for (Pending pending : waiting.values()) pending.timeout().cancel();
        waiting.clear();
    }
}
