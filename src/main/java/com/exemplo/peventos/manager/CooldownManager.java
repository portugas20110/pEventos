package com.exemplo.peventos.manager;

import com.exemplo.peventos.PEventos;
import org.bukkit.Bukkit;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public final class CooldownManager {

    public enum Modo {
        BOSSBAR, TITULO
    }

    private final PEventos plugin;
    private BossBar bar;
    private BukkitTask task;
    private int total;
    private int remaining;
    private Modo modo;
    private final Map<UUID, Integer> ultimoTitulo = new HashMap<>();

    public CooldownManager(PEventos plugin) {
        this.plugin = plugin;
        this.modo = Modo.valueOf(plugin.getConfig().getString("cooldown.modo", "BOSSBAR"));
    }

    public boolean isActive() {
        return task != null;
    }

    public Modo getModo() { return modo; }

    public void setModo(Modo modo) {
        this.modo = modo == null ? Modo.BOSSBAR : modo;
        plugin.getConfig().set("cooldown.modo", modo.name());
        plugin.saveConfig();
    }

    public void start(CommandSender sender, int seconds) {
        int max = plugin.getConfig().getInt("cooldown.max-segundos");
        if (seconds < 1 || seconds > max) {
            plugin.messages().send(sender, "cooldown-invalido", "max", String.valueOf(max));
            return;
        }
        stopQuiet();
        total = seconds;
        remaining = seconds;
        if (modo == Modo.BOSSBAR) {
            bar = Bukkit.createBossBar(title(), color(), style());
            bar.setProgress(1.0);
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (inEvent(player)) bar.addPlayer(player);
            }
        }
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 20L, 20L);
        plugin.messages().broadcast("cooldown-iniciado", "tempo", format(seconds));
    }

    public void stop(CommandSender sender) {
        if (!isActive()) {
            plugin.messages().send(sender, "cooldown-nao-ativo");
            return;
        }
        stopQuiet();
        plugin.messages().broadcast("cooldown-parado");
    }

    public void stopQuiet() {
        if (task != null) {
            task.cancel();
            task = null;
        }
        if (bar != null) {
            bar.removeAll();
            bar = null;
        }
        ultimoTitulo.clear();
    }

    public void handleJoin(Player player) {
        if (bar != null && inEvent(player)) bar.addPlayer(player);
    }

    public void handleQuit(Player player) {
        if (bar != null) bar.removePlayer(player);
    }

    public void handleWorldChange(Player player) {
        if (bar == null) return;
        if (inEvent(player)) bar.addPlayer(player);
        else bar.removePlayer(player);
    }

    private boolean inEvent(Player player) {
        return plugin.entrada().isEventWorld(player.getWorld());
    }

    public String format(int seconds) {
        int h = seconds / 3600;
        int m = (seconds % 3600) / 60;
        int s = seconds % 60;
        return h > 0 ? String.format("%d:%02d:%02d", h, m, s) : String.format("%d:%02d", m, s);
    }

    private void tick() {
        remaining--;
        if (remaining <= 0) {
            stopQuiet();
            plugin.messages().broadcast("cooldown-fim");
            plugin.refreshMenus();
            return;
        }
        if (modo == Modo.BOSSBAR) {
            if (bar != null) {
                bar.setTitle(title());
                bar.setProgress(Math.max(0.0, Math.min(1.0, remaining / (double) total)));
            }
        } else {
            // Modo título: apenas os números, em laranja e negrito.
            String t = plugin.messages().color("&6&l" + format(remaining));
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (!inEvent(player)) continue;
                Integer last = ultimoTitulo.get(player.getUniqueId());
                if (last != null && last == remaining) continue;
                ultimoTitulo.put(player.getUniqueId(), remaining);
                player.sendTitle(t, "", 10, 20, 10);
                player.playSound(player.getLocation(), org.bukkit.Sound.BLOCK_NOTE_BLOCK_PLING, 1f, 1f);
            }
        }
    }

    private String title() {
        return plugin.messages().msg("cooldown-titulo", "tempo", format(remaining));
    }

    private BarColor color() {
        try {
            return BarColor.valueOf(plugin.getConfig().getString("cooldown.bossbar.cor").toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException | NullPointerException e) {
            return BarColor.YELLOW;
        }
    }

    private BarStyle style() {
        try {
            return BarStyle.valueOf(plugin.getConfig().getString("cooldown.bossbar.estilo").toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException | NullPointerException e) {
            return BarStyle.SOLID;
        }
    }
}
