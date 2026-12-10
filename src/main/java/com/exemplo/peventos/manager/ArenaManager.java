package com.exemplo.peventos.manager;

import com.exemplo.peventos.PEventos;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;










public final class ArenaManager {

    private final PEventos plugin;
    private final File settingsFile;
    private final File backupFile;
    private final YamlConfiguration yaml;

    private Material block;
    private int width;
    private int height;
    private boolean ceiling;
    private boolean floor;
    private boolean ceilingBarrier;

    
    private boolean built;
    private String worldName;

    private boolean busy;
    private BukkitTask task;

    public ArenaManager(PEventos plugin) {
        this.plugin = plugin;
        this.settingsFile = new File(plugin.getDataFolder(), "arena.yml");
        this.backupFile = new File(plugin.getDataFolder(), "arena-backup.txt");
        this.yaml = YamlConfiguration.loadConfiguration(settingsFile);

        Material parsed = Material.matchMaterial(String.valueOf(
                yaml.getString("bloco", plugin.getConfig().getString("arena.bloco-padrao"))));
        this.block = isValidBlock(parsed) ? parsed : Material.STONE_BRICKS;
        this.width = clampWidth(yaml.getInt("largura", plugin.getConfig().getInt("arena.largura-padrao")));
        this.height = clampHeight(yaml.getInt("altura", plugin.getConfig().getInt("arena.altura-padrao")));
        this.ceiling = yaml.getBoolean("teto", plugin.getConfig().getBoolean("arena.teto"));
        this.floor = yaml.getBoolean("chao", plugin.getConfig().getBoolean("arena.chao"));
        this.ceilingBarrier = yaml.getBoolean("teto-barreira", plugin.getConfig().getBoolean("arena.teto-barreira"));

        
        this.built = yaml.getBoolean("construida", backupFile.exists());
        this.worldName = yaml.getString("mundo");
    }

    

    public Material getBlock() { return block; }
    public int getWidth() { return width; }
    public int getHeight() { return height; }
    public boolean isCeiling() { return ceiling; }
    public boolean isFloor() { return floor; }
    public boolean isCeilingBarrier() { return ceilingBarrier; }
    public boolean isBusy() { return busy; }

    
    public boolean exists() { return built || backupFile.exists(); }

    public boolean setBlock(Material material) {
        if (!isValidBlock(material)) return false;
        block = material;
        save();
        return true;
    }

    public void setWidth(int value) {
        width = clampWidth(value);
        save();
    }

    public void setHeight(int value) {
        height = clampHeight(value);
        save();
    }

    public boolean toggleCeiling() {
        ceiling = !ceiling;
        save();
        return ceiling;
    }

    public boolean toggleFloor() {
        floor = !floor;
        save();
        return floor;
    }

    public boolean toggleCeilingBarrier() {
        ceilingBarrier = !ceilingBarrier;
        save();
        return ceilingBarrier;
    }

    private boolean isValidBlock(Material material) {
        return material != null && material.isBlock() && material.isSolid() && !material.isAir();
    }

    private int clampWidth(int value) {
        return Math.max(3, Math.min(value, plugin.getConfig().getInt("arena.largura-max")));
    }

    private int clampHeight(int value) {
        return Math.max(2, Math.min(value, plugin.getConfig().getInt("arena.altura-max")));
    }

    private void save() {
        yaml.set("bloco", block.name());
        yaml.set("largura", width);
        yaml.set("altura", height);
        yaml.set("teto", ceiling);
        yaml.set("chao", floor);
        yaml.set("teto-barreira", ceilingBarrier);
        yaml.set("construida", built);
        if (worldName == null) yaml.set("mundo", null);
        else yaml.set("mundo", worldName);
        try {
            plugin.getDataFolder().mkdirs();
            yaml.save(settingsFile);
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, "Não foi possível salvar o arena.yml", e);
        }
    }

    
    public void resetBusy() {
        if (task != null) {
            task.cancel();
            task = null;
        }
        busy = false;
    }

    

    public void create(Player player) {
        if (busy) {
            plugin.messages().send(player, "arena-ocupada");
            return;
        }
        if (exists()) {
            plugin.messages().send(player, "arena-ja-existe");
            return;
        }
        World world = player.getWorld();
        Location loc = player.getLocation();
        int cx = loc.getBlockX();
        int cy = loc.getBlockY();
        int cz = loc.getBlockZ();
        int minX = cx - width / 2;
        int maxX = minX + width - 1;
        int minZ = cz - width / 2;
        int maxZ = minZ + width - 1;
        int floorY = cy - 1;
        int ceilY = cy + height;
        if (floorY < world.getMinHeight() || ceilY >= world.getMaxHeight()) {
            plugin.messages().send(player, "arena-fora-do-mundo");
            return;
        }

        int yFrom = floor ? floorY : cy;
        int yTo = ceiling ? ceilY : ceilY - 1;
        BlockData data = block.createBlockData();
        BlockData barrierData = Material.BARRIER.createBlockData();

        
        
        
        List<int[]> positions = new ArrayList<>();
        plugin.getDataFolder().mkdirs();
        try (BufferedWriter writer = Files.newBufferedWriter(backupFile.toPath(), StandardCharsets.UTF_8)) {
            writer.write(world.getName());
            writer.newLine();
            for (int x = minX; x <= maxX; x++) {
                for (int z = minZ; z <= maxZ; z++) {
                    boolean edge = x == minX || x == maxX || z == minZ || z == maxZ;
                    for (int y = yFrom; y <= yTo; y++) {
                        boolean isCeil = ceiling && y == ceilY;
                        boolean surface = (floor && y == floorY) || isCeil;
                        if (!edge && !surface) continue;
                        BlockData old = world.getBlockAt(x, y, z).getBlockData();
                        writer.write(x + ";" + y + ";" + z + ";" + old.getAsString());
                        writer.newLine();
                        positions.add(new int[]{x, y, z, isCeil && ceilingBarrier ? 1 : 0});
                    }
                }
            }
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, "Erro ao gravar o backup da arena", e);
            backupFile.delete();
            plugin.messages().send(player, "arena-erro-backup");
            return;
        }

        
        
        built = true;
        worldName = world.getName();
        save();

        busy = true;
        plugin.messages().send(player, "arena-iniciada", "blocos", String.valueOf(positions.size()));
        int perTick = Math.max(1, plugin.getConfig().getInt("arena.blocos-por-tick"));

        task = new BukkitRunnable() {
            private int index = 0;

            @Override
            public void run() {
                try {
                    int end = Math.min(index + perTick, positions.size());
                    for (; index < end; index++) {
                        int[] p = positions.get(index);
                        world.getBlockAt(p[0], p[1], p[2]).setBlockData(p[3] == 1 ? barrierData : data, false);
                    }
                    if (index >= positions.size()) {
                        cancel();
                        task = null;
                        busy = false;
                        plugin.messages().send(player, "arena-criada", "blocos", String.valueOf(positions.size()));
                        plugin.refreshMenus();
                    }
                } catch (Throwable t) {
                    cancel();
                    task = null;
                    busy = false;
                    plugin.getLogger().log(Level.WARNING, "Erro ao construir a arena; use /evento arena remover", t);
                }
            }
        }.runTaskTimer(plugin, 1L, 1L);
    }

    

    public void remove(CommandSender sender) {
        remove(sender, false);
    }

    




    public void remove(CommandSender sender, boolean force) {
        if (busy && !force) {
            plugin.messages().send(sender, "arena-ocupada");
            return;
        }
        if (!exists() && !force) {
            plugin.messages().send(sender, "arena-nao-existe");
            return;
        }

        
        if (busy && force) resetBusy();

        List<String> lines = new ArrayList<>();
        boolean readable = backupFile.exists();
        if (readable) {
            try (BufferedReader reader = Files.newBufferedReader(backupFile.toPath(), StandardCharsets.UTF_8)) {
                String line;
                while ((line = reader.readLine()) != null) lines.add(line);
            } catch (IOException e) {
                plugin.getLogger().log(Level.WARNING, "Erro ao ler o backup da arena", e);
                readable = false;
            }
        }

        String name = lines.isEmpty() ? worldName : lines.get(0);
        World world = null;
        if (name != null && !name.isBlank()) {
            world = Bukkit.getWorld(name);
            if (world == null) {
                
                try {
                    File container = plugin.getServer().getWorldContainer();
                    if (new File(container, name).isDirectory()) {
                        world = Bukkit.createWorld(new WorldCreator(name));
                    }
                } catch (Throwable ignored) {
                    world = null;
                }
            }
        }

        
        if (!readable || lines.isEmpty() || world == null) {
            clearState();
            plugin.messages().send(sender, world == null ? "arena-mundo-ausente" : "arena-sem-backup");
            plugin.refreshMenus();
            return;
        }

        busy = true;
        int perTick = Math.max(1, plugin.getConfig().getInt("arena.blocos-por-tick"));
        final World targetWorld = world;
        task = new BukkitRunnable() {
            private int index = 1; 

            @Override
            public void run() {
                try {
                    int end = Math.min(index + perTick, lines.size());
                    for (; index < end; index++) {
                        String[] parts = lines.get(index).split(";", 4);
                        if (parts.length < 4) continue;
                        try {
                            BlockData old = Bukkit.createBlockData(parts[3]);
                            targetWorld.getBlockAt(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]),
                                    Integer.parseInt(parts[2])).setBlockData(old, false);
                        } catch (IllegalArgumentException ignored) {
                            
                        }
                    }
                    if (index >= lines.size()) {
                        cancel();
                        task = null;
                        clearState();
                        plugin.messages().send(sender, "arena-removida");
                        plugin.refreshMenus();
                    }
                } catch (Throwable t) {
                    cancel();
                    task = null;
                    busy = false;
                    plugin.getLogger().log(Level.WARNING, "Erro ao remover a arena; estado mantido para nova tentativa", t);
                }
            }
        }.runTaskTimer(plugin, 1L, 1L);
    }

    
    private void clearState() {
        built = false;
        worldName = null;
        backupFile.delete();
        save();
        busy = false;
    }
}
