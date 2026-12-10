package com.exemplo.peventos.manager;

import com.exemplo.peventos.PEventos;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.Sign;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.type.Leaves;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.logging.Level;

public final class BarreiraBackupManager {

    private static final BlockData AIR = Material.AIR.createBlockData();

    private final PEventos plugin;
    private final File file;
    private boolean busy;
    private CommandSender pending;
    private BreakRecorder breakRecorder;

    public BarreiraBackupManager(PEventos plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "barreira-backup.txt");
    }

    public boolean exists() { return file.exists(); }
    public boolean isBusy() { return busy; }

    private static long key(int x, int y, int z) {
        return (((long) x & 0x3FFFFFFL) << 36)
                | (((long) z & 0x3FFFFFFL) << 10)
                | ((long) y & 0x3FFL);
    }

    public void capture(CommandSender sender, Location center, double side) {
        if (busy) {
            plugin.messages().send(sender, "barreira-backup-ocupado");
            return;
        }
        World world = center.getWorld();
        int half = Math.max(1, (int) Math.round(side) / 2);
        if (!plugin.getConfig().getBoolean("barreira.backup.largura-completa", true)) {
            int cap = Math.max(4, plugin.getConfig().getInt("barreira.backup.limite-lado", 200));
            half = Math.min(half, cap / 2);
        }
        half = Math.min(half, 400);

        int minX = center.getBlockX() - half;
        int maxX = center.getBlockX() + half - 1;
        int minZ = center.getBlockZ() - half;
        int maxZ = center.getBlockZ() + half - 1;
        int minY;
        int maxY;
        if (plugin.getConfig().getBoolean("barreira.backup.altura-completa", true)) {
            minY = world.getMinHeight();
            maxY = world.getMaxHeight() - 1;
        } else {
            int below = Math.max(0, plugin.getConfig().getInt("barreira.backup.abaixo", 12));
            int above = Math.max(0, plugin.getConfig().getInt("barreira.backup.acima", 96));
            minY = Math.max(world.getMinHeight(), center.getBlockY() - below);
            maxY = Math.min(world.getMaxHeight() - 1, center.getBlockY() + above);
        }
        if (maxY < minY) {
            plugin.messages().send(sender, "barreira-backup-erro");
            return;
        }

        int dx = maxX - minX + 1;
        int dy = maxY - minY + 1;
        int dz = maxZ - minZ + 1;
        long total = (long) dx * dy * dz;
        int perTick = perTick();

        busy = true;
        List<String> lines = new ArrayList<>();
        lines.add("WORLD " + world.getName());
        lines.add("AREA " + minX + " " + minY + " " + minZ + " " + maxX + " " + maxY + " " + maxZ);
        List<String> breakLines = new ArrayList<>();
        breakRecorder = new BreakRecorder(world, minX, minY, minZ, maxX, maxY, maxZ, breakLines);
        Bukkit.getPluginManager().registerEvents(breakRecorder, plugin);

        new BukkitRunnable() {
            long index = 0;
            int lastChunkX = Integer.MIN_VALUE;
            int lastChunkZ = Integer.MIN_VALUE;
            Chunk chunk;

            @Override
            public void run() {
                long end = Math.min(index + perTick, total);
                for (; index < end; index++) {
                    int x = minX + (int) ((index / ((long) dy * dz)) % dx);
                    int z = minZ + (int) ((index / dy) % dz);
                    int y = minY + (int) (index % dy);

                    int cx = x >> 4;
                    int cz = z >> 4;
                    if (chunk == null || cx != lastChunkX || cz != lastChunkZ) {
                        lastChunkX = cx;
                        lastChunkZ = cz;
                        chunk = world.getChunkAt(cx, cz);
                    }

                    Block block = chunk.getBlock(x & 15, y, z & 15);
                    BlockData data = block.getBlockData();
                    if (data.matches(AIR)) continue;

                    lines.add("B " + x + ";" + y + ";" + z + ";" + data.getAsString());
                    BlockState state = block.getState();
                    if (state instanceof InventoryHolder holder) {
                        YamlConfiguration inv = new YamlConfiguration();
                        inv.set("i", holder.getInventory().getContents());
                        String b64 = Base64.getEncoder().encodeToString(
                                inv.saveToString().getBytes(StandardCharsets.UTF_8));
                        lines.add("C " + x + ";" + y + ";" + z + ";" + b64);
                    } else if (state instanceof Sign sign) {
                        String[] text = sign.getLines();
                        String b64 = Base64.getEncoder().encodeToString(
                                String.join("\n", text).getBytes(StandardCharsets.UTF_8));
                        lines.add("S " + x + ";" + y + ";" + z + ";" + b64);
                    }
                }

                if (index < total) return;

                lines.addAll(breakLines);
                if (breakRecorder != null) {
                    HandlerList.unregisterAll(breakRecorder);
                    breakRecorder = null;
                }

                boolean saved;
                try {
                    plugin.getDataFolder().mkdirs();
                    Files.write(file.toPath(), lines, StandardCharsets.UTF_8);
                    saved = true;
                } catch (IOException e) {
                    plugin.getLogger().log(Level.WARNING, "Não foi possível gravar o backup da barreira", e);
                    plugin.messages().send(sender, "barreira-backup-erro");
                    saved = false;
                }
                busy = false;
                if (saved) {
                    plugin.messages().send(sender, "barreira-backup-criado",
                            "lado", String.valueOf(dx),
                            "blocos", String.valueOf(Math.max(0, lines.size() - 2)));
                }
                plugin.refreshMenus();
                runPending();
                cancel();
            }
        }.runTaskTimer(plugin, 1L, 1L);
    }

    public void restore(CommandSender sender) {
        if (busy) {
            pending = sender;
            plugin.messages().send(sender, "barreira-backup-aguardando");
            return;
        }
        if (!exists()) {
            plugin.messages().send(sender, "barreira-backup-inexistente");
            return;
        }

        List<String> lines;
        try {
            lines = new ArrayList<>(Files.readAllLines(file.toPath(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, "Não foi possível ler o backup da barreira", e);
            plugin.messages().send(sender, "barreira-backup-erro");
            return;
        }

        World world = null;
        int[] area = null;
        List<BlockRec> blocks = new ArrayList<>();
        Set<Long> savedPositions = new HashSet<>();
        List<InvRec> containers = new ArrayList<>();
        List<SignRec> signs = new ArrayList<>();
        int invalid = 0;

        for (String line : lines) {
            if (line.startsWith("WORLD ")) {
                world = Bukkit.getWorld(line.substring(6).trim());
            } else if (line.startsWith("AREA ")) {
                String[] p = line.substring(5).trim().split(" ");
                if (p.length == 6) {
                    try {
                        area = new int[]{Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2]),
                                Integer.parseInt(p[3]), Integer.parseInt(p[4]), Integer.parseInt(p[5])};
                    } catch (NumberFormatException e) {
                        area = null;
                    }
                }
            } else if (line.length() > 2 && line.charAt(1) == ' ') {
                String[] p = line.substring(2).split(";", 4);
                if (p.length < 4) continue;
                try {
                    int x = Integer.parseInt(p[0]);
                    int y = Integer.parseInt(p[1]);
                    int z = Integer.parseInt(p[2]);
                    char type = line.charAt(0);
                    if (type == 'B') {
                        BlockData data = Bukkit.createBlockData(p[3]);
                        blocks.add(new BlockRec(x, y, z, data));
                        savedPositions.add(key(x, y, z));
                    } else if (type == 'C') {
                        YamlConfiguration inv = new YamlConfiguration();
                        inv.loadFromString(new String(Base64.getDecoder().decode(p[3]), StandardCharsets.UTF_8));
                        Object raw = inv.get("i");
                        if (raw instanceof List<?> list) {
                            ItemStack[] items = list.stream()
                                    .filter(ItemStack.class::isInstance)
                                    .map(ItemStack.class::cast)
                                    .toArray(ItemStack[]::new);
                            containers.add(new InvRec(x, y, z, items));
                        }
                    } else if (type == 'S') {
                        String decoded = new String(Base64.getDecoder().decode(p[3]), StandardCharsets.UTF_8);
                        signs.add(new SignRec(x, y, z, decoded.split("\\n", 4)));
                    }
                } catch (IllegalArgumentException | InvalidConfigurationException e) {
                    invalid++;
                }
            }
        }

        if (world == null || area == null || blocks.isEmpty()) {
            plugin.messages().send(sender, "barreira-backup-mundo-ausente");
            return;
        }
        if (invalid > 0) {
            plugin.getLogger().warning("[pEventos] Backup da barreira: " + invalid
                    + " linha(s) inválida(s) ignorada(s).");
        }

        World targetWorld = world;
        int minX = area[0], minY = area[1], minZ = area[2];
        int maxX = area[3], maxY = area[4], maxZ = area[5];
        int dx = maxX - minX + 1;
        int dy = maxY - minY + 1;
        int dz = maxZ - minZ + 1;
        long total = (long) dx * dy * dz;
        int perTick = perTick();
        boolean clearEntities = plugin.getConfig().getBoolean("barreira.backup.limpar-entidades", true);
        final int invalidLines = invalid;

        busy = true;
        new BukkitRunnable() {
            int phase = 0;
            long index = 0;
            int lastChunkX = Integer.MIN_VALUE;
            int lastChunkZ = Integer.MIN_VALUE;
            int changed = 0;
            Chunk chunk;

            @Override
            public void run() {
                if (phase == 0) {
                    long end = Math.min(index + perTick, total);
                    for (; index < end; index++) {
                        int x = minX + (int) ((index / ((long) dy * dz)) % dx);
                        int z = minZ + (int) ((index / dy) % dz);
                        int y = minY + (int) (index % dy);

                        int cx = x >> 4;
                        int cz = z >> 4;
                        if (chunk == null || cx != lastChunkX || cz != lastChunkZ) {
                            lastChunkX = cx;
                            lastChunkZ = cz;
                            chunk = targetWorld.getChunkAt(cx, cz);
                        }
                        Block block = chunk.getBlock(x & 15, y, z & 15);
                        if (block.isEmpty() || savedPositions.contains(key(x, y, z))) continue;
                        block.setBlockData(AIR, false);
                        changed++;
                    }
                    if (index >= total) {
                        phase = 1;
                        index = 0;
                    }
                    return;
                }

                if (phase == 1) {
                    int end = (int) Math.min(index + perTick, blocks.size());
                    for (; index < end; index++) {
                        BlockRec rec = blocks.get((int) index);
                        BlockData data = rec.data();
                        if (data instanceof Leaves leaves) leaves.setPersistent(true);
                        Block block = targetWorld.getBlockAt(rec.x(), rec.y(), rec.z());
                        if (!block.getBlockData().matches(data)) {
                            block.setBlockData(data, false);
                            changed++;
                        }
                    }
                    if (index >= blocks.size()) {
                        phase = 2;
                        index = 0;
                    }
                    return;
                }

                for (InvRec rec : containers) {
                    BlockState state = targetWorld.getBlockAt(rec.x(), rec.y(), rec.z()).getState();
                    if (state instanceof InventoryHolder holder) {
                        holder.getInventory().setContents(rec.items());
                        state.update();
                        changed++;
                    }
                }
                for (SignRec rec : signs) {
                    BlockState state = targetWorld.getBlockAt(rec.x(), rec.y(), rec.z()).getState();
                    if (state instanceof Sign sign) {
                        for (int i = 0; i < sign.getLines().length && i < rec.lines().length; i++) {
                            sign.setLine(i, rec.lines()[i]);
                        }
                        sign.update();
                        changed++;
                    }
                }
                if (clearEntities) {
                    for (Entity entity : new ArrayList<>(targetWorld.getEntities())) {
                        if (!(entity instanceof Item || entity instanceof Mob)) continue;
                        if (entity.getLocation().getX() >= minX && entity.getLocation().getX() <= maxX + 1
                                && entity.getLocation().getY() >= minY && entity.getLocation().getY() <= maxY + 1
                                && entity.getLocation().getZ() >= minZ && entity.getLocation().getZ() <= maxZ + 1) {
                            entity.remove();
                        }
                    }
                }

                busy = false;
                if (changed > 0) {
                    plugin.messages().send(sender, "barreira-backup-restaurado",
                            "blocos", String.valueOf(changed));
                } else {
                    plugin.messages().send(sender, "barreira-backup-sem-alteracoes");
                }
                if (invalidLines > 0) {
                    plugin.getLogger().warning("[pEventos] Restauro da barreira: " + invalidLines
                            + " linha(s) do backup eram inválidas e não foram restauradas.");
                }
                plugin.refreshMenus();
                runPending();
                cancel();
            }
        }.runTaskTimer(plugin, 1L, 1L);
    }

    private void runPending() {
        CommandSender target = pending;
        pending = null;
        if (target != null) {
            Bukkit.getScheduler().runTask(plugin, () -> restore(target));
        }
    }

    private int perTick() {
        return Math.max(100, plugin.getConfig().getInt("barreira.backup.blocos-por-tick", 20000));
    }

    public void cancel() {
        if (breakRecorder != null) {
            HandlerList.unregisterAll(breakRecorder);
            breakRecorder = null;
        }
        pending = null;
        busy = false;
    }

    private final class BreakRecorder implements Listener {
        private final World world;
        private final int minX, minY, minZ, maxX, maxY, maxZ;
        private final List<String> records;

        BreakRecorder(World world, int minX, int minY, int minZ, int maxX, int maxY, int maxZ, List<String> records) {
            this.world = world;
            this.minX = minX;
            this.minY = minY;
            this.minZ = minZ;
            this.maxX = maxX;
            this.maxY = maxY;
            this.maxZ = maxZ;
            this.records = records;
        }

        @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
        public void onBreak(BlockBreakEvent event) {
            Block block = event.getBlock();
            if (!block.getWorld().equals(world)) return;
            int x = block.getX();
            int y = block.getY();
            int z = block.getZ();
            if (x < minX || x > maxX || y < minY || y > maxY || z < minZ || z > maxZ) return;
            BlockData data = block.getBlockData();
            if (data.matches(AIR)) return;
            records.add("B " + x + ";" + y + ";" + z + ";" + data.getAsString());
            BlockState state = block.getState();
            if (state instanceof InventoryHolder holder) {
                YamlConfiguration inv = new YamlConfiguration();
                inv.set("i", holder.getInventory().getContents());
                String b64 = Base64.getEncoder().encodeToString(
                        inv.saveToString().getBytes(StandardCharsets.UTF_8));
                records.add("C " + x + ";" + y + ";" + z + ";" + b64);
            } else if (state instanceof Sign sign) {
                String b64 = Base64.getEncoder().encodeToString(
                        String.join("\n", sign.getLines()).getBytes(StandardCharsets.UTF_8));
                records.add("S " + x + ";" + y + ";" + z + ";" + b64);
            }
        }
    }

    private record BlockRec(int x, int y, int z, BlockData data) { }
    private record InvRec(int x, int y, int z, ItemStack[] items) { }
    private record SignRec(int x, int y, int z, String[] lines) { }
}
