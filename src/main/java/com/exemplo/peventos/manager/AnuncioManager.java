package com.exemplo.peventos.manager;

import com.exemplo.peventos.PEventos;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public final class AnuncioManager {

    private final PEventos plugin;
    private final Map<UUID, BukkitTask> waiting = new HashMap<>();
    private final Map<UUID, String> pendingColor = new HashMap<>();

    public AnuncioManager(PEventos plugin) {
        this.plugin = plugin;
    }

    public String resolveColor(String input) {
        if (input == null || input.isBlank()) return null;
        String raw = input.trim();
        if (raw.startsWith("&")) raw = raw.substring(1);
        if (raw.startsWith("#")) {
            return raw.matches("#[A-Fa-f0-9]{6}") ? raw : null;
        }
        if (raw.length() == 1) {
            ChatColor color = ChatColor.getByChar(raw.charAt(0));
            if (color != null && color.isColor()) return String.valueOf(color.getChar());
        }
        try {
            ChatColor color = ChatColor.valueOf(raw.toUpperCase(Locale.ROOT));
            if (color.isColor()) return String.valueOf(color.getChar());
        } catch (IllegalArgumentException ignored) {
        }
        return null;
    }

    public String selectedColor() {
        String raw = plugin.getConfig().getString("anuncio.cor", "GOLD");
        if (raw != null && !raw.isBlank()) {
            String resolved = resolveColor(raw);
            if (resolved != null) return resolved;
        }
        return "6";
    }

    public String emphasize(String text, String color) {
        if (text == null) return "";
        String resolved = color == null ? null : resolveColor(color);
        if (resolved == null) resolved = selectedColor();
        String body = plugin.messages().prefix() + "&l&" + resolved + text + "&r";
        return plugin.messages().color(body);
    }

    public String emphasize(String text) {
        return emphasize(text, null);
    }

    public boolean isWaiting(UUID uuid) {
        return waiting.containsKey(uuid);
    }

    public void start(Player player) {
        start(player, null);
    }

    public void start(Player player, String color) {
        String resolved = color == null || color.isBlank() ? null : resolveColor(color);
        if (color != null && !color.isBlank() && resolved == null) {
            plugin.messages().send(player, "anuncio-cor-invalida");
            return;
        }
        player.closeInventory();
        cancel(player.getUniqueId());
        pendingColor.put(player.getUniqueId(), resolved == null ? selectedColor() : resolved);
        int seconds = plugin.getConfig().getInt("anuncio.tempo-limite-segundos", 60);
        UUID uuid = player.getUniqueId();
        BukkitTask timeout = Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (waiting.remove(uuid) != null) {
                pendingColor.remove(uuid);
                Player online = Bukkit.getPlayer(uuid);
                if (online != null) plugin.messages().send(online, "anuncio-tempo-esgotado");
            }
        }, seconds * 20L);
        waiting.put(uuid, timeout);
        plugin.messages().send(player, "anuncio-escreva", "tempo", String.valueOf(seconds));
    }

    public void handleChat(Player player, String message) {
        UUID uuid = player.getUniqueId();
        if (!waiting.containsKey(uuid)) return;
        String color = pendingColor.get(uuid);
        cancel(uuid);
        if (message.trim().equalsIgnoreCase("cancelar")) {
            plugin.messages().send(player, "anuncio-cancelado");
            return;
        }
        send(player, message, color);
    }

    public void cancel(UUID uuid) {
        BukkitTask task = waiting.remove(uuid);
        if (task != null) task.cancel();
        pendingColor.remove(uuid);
    }

    public void cancelAll() {
        for (BukkitTask task : waiting.values()) task.cancel();
        waiting.clear();
        pendingColor.clear();
    }

    public void send(Player carrier, String text) {
        send(carrier, text, null);
    }

    public void send(Player carrier, String text, String color) {
        String trimmed = text == null ? "" : text.trim();
        if (trimmed.isEmpty()) {
            plugin.messages().send(carrier, "anuncio-vazio");
            return;
        }
        int max = plugin.getConfig().getInt("anuncio.max-caracteres", 256);
        if (trimmed.length() > max) {
            plugin.messages().send(carrier, "anuncio-longo", "max", String.valueOf(max));
            return;
        }
        String body = emphasize(trimmed, color);
        for (Player online : Bukkit.getOnlinePlayers()) online.sendMessage(body);
        Bukkit.getConsoleSender().sendMessage(body);
        plugin.messages().send(carrier, "anuncio-enviado");
    }
}
