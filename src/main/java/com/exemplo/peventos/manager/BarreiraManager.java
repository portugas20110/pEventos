package com.exemplo.peventos.manager;

import com.exemplo.peventos.PEventos;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.WorldBorder;
import org.bukkit.GameMode;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;






public final class BarreiraManager {

    
    public static final double MAX_SIZE = 59999968;
    
    private static final double NONE = 5.0E7;

    private final PEventos plugin;
    private final File file;
    private final YamlConfiguration yaml;
    private final BarreiraBackupManager backup;

    private double initial;
    private int amount;
    private long interval;      
    private double min;
    private boolean smooth;
    private String worldName;

    private BukkitTask task;
    private BukkitTask countdownTask;
    private BukkitTask enforceTask;
    private final Map<UUID, Long> lastWarn = new HashMap<>();
    private double autoTarget;
    private long nextStepMillis;

    public BarreiraManager(PEventos plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "barreira.yml");
        this.yaml = YamlConfiguration.loadConfiguration(file);
        this.backup = new BarreiraBackupManager(plugin);
        var cfg = plugin.getConfig();
        this.initial = clampSize(yaml.getDouble("tamanho-inicial", cfg.getDouble("barreira.tamanho-inicial")));
        this.amount = Math.max(1, yaml.getInt("blocos-por-passo", cfg.getInt("barreira.blocos-por-passo")));
        this.interval = Math.max(1, yaml.getLong("intervalo-segundos", cfg.getLong("barreira.intervalo-segundos")));
        this.min = clampSize(yaml.getDouble("tamanho-minimo", cfg.getDouble("barreira.tamanho-minimo")));
        this.smooth = yaml.getBoolean("suave", cfg.getBoolean("barreira.suave"));
        this.worldName = yaml.getString("mundo");
        this.enforceTask = Bukkit.getScheduler().runTaskTimer(plugin, this::enforce, 10L, 10L);
    }

    

    public double getInitial() { return initial; }
    public int getAmount() { return amount; }
    public long getInterval() { return interval; }
    public double getMin() { return min; }
    public boolean isSmooth() { return smooth; }
    public boolean isAuto() { return task != null; }
    public boolean hasBackup() { return backup.exists(); }
    public boolean isBackupBusy() { return backup.isBusy(); }

    public String worldName() { return worldName; }

    public void setWorldName(String name) {
        worldName = name == null || name.isBlank() ? null : name.trim();
        save();
        plugin.refreshMenus();
    }

    
    public void restoreBackup(CommandSender sender) {
        if (lockedByMode(sender)) return;
        backup.restore(sender);
    }
    public void cancelBackup() { backup.cancel(); }

    private boolean lockedByMode(CommandSender sender) {
        if (plugin.modo() != null && plugin.modo().isPilaresActive()) {
            plugin.messages().send(sender, "modo-parar-antes-barreira");
            return true;
        }
        return false;
    }

    public World world() {
        World world = worldName == null ? null : Bukkit.getWorld(worldName);
        return world != null ? world : Bukkit.getWorlds().get(0);
    }

    public boolean isDefined() {
        return world().getWorldBorder().getSize() < NONE;
    }

    public double currentSize() {
        return world().getWorldBorder().getSize();
    }

    
    public String currentSizeText() {
        return isDefined() ? num(currentSize()) : null;
    }

    public static String num(double value) {
        return value == Math.rint(value) ? String.valueOf((long) value) : String.format("%.1f", value);
    }

    
    public static String format(long seconds) {
        long h = seconds / 3600;
        long m = (seconds % 3600) / 60;
        long s = seconds % 60;
        StringBuilder sb = new StringBuilder();
        if (h > 0) sb.append(h).append('h');
        if (m > 0) sb.append(m).append('m');
        if (s > 0 || sb.length() == 0) sb.append(s).append('s');
        return sb.toString();
    }

    
    public static long parseDuration(String text) {
        if (text == null || text.isBlank()) return -1;
        String t = text.trim().toLowerCase();
        try {
            if (t.matches("\\d+")) return Long.parseLong(t);
            if (!t.matches("(\\d+h)?(\\d+m)?(\\d+s)?")) return -1;
            long total = 0;
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d+)([hms])").matcher(t);
            while (m.find()) {
                long v = Long.parseLong(m.group(1));
                total += switch (m.group(2)) {
                    case "h" -> v * 3600;
                    case "m" -> v * 60;
                    default -> v;
                };
            }
            return total > 0 ? total : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    

    public void setInitial(double value) { initial = clampSize(value); save(); }
    public void setAmount(int value) { amount = Math.max(1, value); save(); }
    public void setMin(double value) { min = clampSize(value); save(); }
    public void toggleSmooth() { smooth = !smooth; save(); }

    public void setInterval(long seconds) {
        interval = Math.max(1, seconds);
        save();
        if (isAuto()) schedule();   
    }

    
    public List<Integer> presets() {
        return plugin.getConfig().getIntegerList("barreira.intervalos-segundos");
    }

    private double clampSize(double value) {
        return Math.max(1, Math.min(value, MAX_SIZE));
    }

    

    
    public void define(Player player) {
        defineAt(player.getLocation(), initial, player);
    }

    public double defineAt(Location loc, double size, CommandSender sender) {
        if (lockedByMode(sender)) return 0;
        stopAutoQuiet();
        World world = loc.getWorld();
        if (world == null) return 0;
        worldName = world.getName();
        WorldBorder border = world.getWorldBorder();
        border.setCenter(loc.getX(), loc.getZ());
        double applied = clampSize(size);
        border.setSize(applied);
        applyDamage(border);
        save();
        plugin.messages().send(sender, "barreira-definida",
                "tamanho", num(applied), "mundo", world.getName());
        if (plugin.getConfig().getBoolean("barreira.backup.ativar", true)) {
            backup.capture(sender, loc, applied);
        }
        plugin.refreshMenus();
        return applied;
    }

    
    public void change(CommandSender sender, double delta) {
        if (!isDefined()) {
            plugin.messages().send(sender, "barreira-nao-definida");
            return;
        }
        WorldBorder border = world().getWorldBorder();
        double target = border.getSize() + delta;
        target = delta < 0 ? Math.max(min, target) : Math.min(MAX_SIZE, target);
        border.setSize(target);
        if (isAuto()) autoTarget = target;
        plugin.messages().send(sender, "barreira-tamanho", "tamanho", num(target), "mundo", world().getName());
        plugin.refreshMenus();
    }

    
    public void setSize(CommandSender sender, double size) {
        if (!isDefined()) {
            plugin.messages().send(sender, "barreira-nao-definida");
            return;
        }
        change(sender, clampSize(size) - world().getWorldBorder().getSize());
    }

    public void startAuto(CommandSender sender) {
        if (!isDefined()) {
            plugin.messages().send(sender, "barreira-nao-definida");
            return;
        }
        WorldBorder border = world().getWorldBorder();
        if (border.getSize() <= min) {
            plugin.messages().send(sender, "barreira-minimo", "minimo", num(min));
            return;
        }
        applyDamage(border);
        autoTarget = border.getSize();
        schedule();
        plugin.messages().broadcast("barreira-auto-iniciada",
                "blocos", String.valueOf(amount), "tempo", format(interval), "minimo", num(min));
        plugin.refreshMenus();
    }

    public void stopAuto(CommandSender sender) {
        if (!isAuto()) {
            plugin.messages().send(sender, "barreira-auto-nao-ativa");
            return;
        }
        stopAutoQuiet();
        plugin.messages().broadcast("barreira-auto-parada");
        plugin.refreshMenus();
    }

    public void stopAutoQuiet() {
        if (task != null) {
            task.cancel();
            task = null;
        }
        stopCountdownQuiet();
    }

    public void reapplyDamage() {
        applyDamage(world().getWorldBorder());
    }

    
    public void reset(CommandSender sender) {
        if (lockedByMode(sender)) return;
        stopAutoQuiet();
        world().getWorldBorder().reset();
        plugin.messages().send(sender, "barreira-resetada");
        if (backup.exists()) backup.restore(sender);
        plugin.refreshMenus();
    }

    public void resetQuiet() {
        resetQuiet(true);
    }

    public void resetQuiet(boolean restoreBackup) {
        stopAutoQuiet();
        world().getWorldBorder().reset();
        if (restoreBackup && backup.exists()) backup.restore(Bukkit.getConsoleSender());
    }

    

    private void schedule() {
        stopAutoQuiet();
        long ticks = Math.max(1, interval * 20L);
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::step, ticks, ticks);
        nextStepMillis = System.currentTimeMillis() + ticks * 50L;
        startCountdown();
    }

    private void startCountdown() {
        stopCountdownQuiet();
        countdownTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tickCountdown, 0L, 20L);
    }

    private void tickCountdown() {
        if (!isAuto()) {
            stopCountdownQuiet();
            return;
        }
        long remaining = (nextStepMillis - System.currentTimeMillis()) / 1000L;
        if (remaining < 0) remaining = 0;
        String text = BarreiraManager.format(remaining) + " até encolher";
        World world = world();
        if (world == null) return;
        for (Player player : world.getPlayers()) {
            if (player.getGameMode() == GameMode.SPECTATOR) continue;
            player.sendActionBar(net.md_5.bungee.api.ChatColor.YELLOW + text);
        }
    }

    private void stopCountdownQuiet() {
        if (countdownTask != null) {
            countdownTask.cancel();
            countdownTask = null;
        }
    }

    private void step() {
        WorldBorder border = world().getWorldBorder();
        if (autoTarget <= min) {
            stopAutoQuiet();
            plugin.refreshMenus();
            return;
        }
        double next = Math.max(min, autoTarget - amount);
        autoTarget = next;
        
        border.setSize(next, smooth ? interval : 0L);
        nextStepMillis = System.currentTimeMillis() + interval * 1000L;
        if (plugin.getConfig().getBoolean("barreira.avisar-passos")) {
            plugin.messages().broadcast("barreira-passo", "tamanho", num(next));
        }
        if (next <= min) {
            stopAutoQuiet();
            plugin.messages().broadcast("barreira-minimo", "minimo", num(min));
        }
        plugin.refreshMenus();
    }

    private void enforce() {
        if (!isDefined()) return;
        var cfg = plugin.getConfig();
        boolean push = cfg.getBoolean("barreira.empurrar-para-dentro", true);
        double damage = cfg.getDouble("barreira.dano-fora", 1.0);
        boolean affectStaff = cfg.getBoolean("barreira.afetar-staff", false);
        boolean warn = cfg.getBoolean("barreira.aviso-fora", true);
        if (!push && damage <= 0) return;

        World world = world();
        WorldBorder border = world.getWorldBorder();
        Location center = border.getCenter();
        double half = border.getSize() / 2.0;
        long now = System.currentTimeMillis();

        for (Player player : world.getPlayers()) {
            if (player.getGameMode() == GameMode.SPECTATOR) continue;
            if (!affectStaff && TimeManager.isStaff(player)) continue;
            Location loc = player.getLocation();
            double dx = loc.getX() - center.getX();
            double dz = loc.getZ() - center.getZ();
            if (Math.abs(dx) <= half && Math.abs(dz) <= half) continue;

            if (damage > 0 && !player.isDead()) player.damage(damage);
            Long last = lastWarn.get(player.getUniqueId());
            if (warn && (last == null || now - last > 3000L)) {
                plugin.messages().send(player, "barreira-fora");
                lastWarn.put(player.getUniqueId(), now);
            }
        }
    }

    public void cancelEnforcement() {
        if (enforceTask != null) {
            enforceTask.cancel();
            enforceTask = null;
        }
        lastWarn.clear();
    }

    private void applyDamage(WorldBorder border) {
        var cfg = plugin.getConfig();
        border.setDamageAmount(cfg.getDouble("barreira.dano-por-bloco"));
        border.setDamageBuffer(cfg.getDouble("barreira.dano-zona-segura"));
        border.setWarningDistance(cfg.getInt("barreira.aviso-distancia"));
    }

    private void save() {
        yaml.set("tamanho-inicial", initial);
        yaml.set("blocos-por-passo", amount);
        yaml.set("intervalo-segundos", interval);
        yaml.set("tamanho-minimo", min);
        yaml.set("suave", smooth);
        yaml.set("mundo", worldName);
        try {
            plugin.getDataFolder().mkdirs();
            yaml.save(file);
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, "Não foi possível salvar o barreira.yml", e);
        }
    }
}
