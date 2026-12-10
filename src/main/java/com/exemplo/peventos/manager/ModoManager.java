package com.exemplo.peventos.manager;

import com.exemplo.peventos.PEventos;
import com.exemplo.peventos.model.ModoDeathAction;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.logging.Level;

public final class ModoManager {

    private static final int COUNTDOWN_SECONDS = 5;

    private static final Set<Material> TECHNICAL = EnumSet.of(
            Material.COMMAND_BLOCK,
            Material.CHAIN_COMMAND_BLOCK,
            Material.REPEATING_COMMAND_BLOCK,
            Material.COMMAND_BLOCK_MINECART,
            Material.STRUCTURE_BLOCK,
            Material.STRUCTURE_VOID,
            Material.JIGSAW,
            Material.BARRIER,
            Material.LIGHT,
            Material.DEBUG_STICK
    );

    private static final List<Material> RANDOM_ITEMS = new ArrayList<>();

    static {
        for (Material material : Material.values()) {
            if (material.isItem() && !material.isAir() && !material.isLegacy()
                    && !TECHNICAL.contains(material)) {
                RANDOM_ITEMS.add(material);
            }
        }
    }

    private record Slot(UUID id, int x, int z) { }

    private final PEventos plugin;
    private final File file;
    private final File pillarsFile;
    private final YamlConfiguration yaml;

    private String pilaresWorld;
    private int pilaresHeight;
    private int pilaresSpacing;
    private int pilaresInterval;
    private ModoDeathAction deathAction;

    private boolean pilaresActive;
    private boolean matchStarted;
    private String activeWorldName;
    private int activeTopY;
    private Location spectatorSpot;
    private Boolean previousPvp;
    private String pvpWorldName;
    private String previousBarreiraWorld;
    private boolean modeBackupCaptured;
    private final List<Slot> slots = new ArrayList<>();
    private final Set<UUID> eliminated = new HashSet<>();
    private final Map<UUID, GameMode> staffModes = new HashMap<>();
    private BukkitTask itemTask;
    private BukkitTask buildTask;
    private BukkitTask countdownTask;
    private BukkitTask freezeTask;
    private boolean countingDown;
    private boolean winnerAnnounced;

    public ModoManager(PEventos plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "modos.yml");
        this.pillarsFile = new File(plugin.getDataFolder(), "pilares-backup.txt");
        this.yaml = YamlConfiguration.loadConfiguration(file);
        var cfg = plugin.getConfig();
        String world = yaml.getString("pilares.mundo", cfg.getString("modos.pilares.mundo", ""));
        this.pilaresWorld = world == null ? "" : world.trim();
        this.pilaresHeight = clamp(yaml.getInt("pilares.altura",
                cfg.getInt("modos.pilares.altura-pilar", 15)), 3, 64);
        this.pilaresSpacing = clamp(yaml.getInt("pilares.espacamento",
                cfg.getInt("modos.pilares.espacamento", 8)), 4, 32);
        this.pilaresInterval = clamp(yaml.getInt("pilares.intervalo",
                cfg.getInt("modos.pilares.intervalo-itens-segundos", 1)), 1, 60);
        this.deathAction = ModoDeathAction.fromKey(yaml.getString("pilares.morte",
                cfg.getString("modos.pilares.morte", "pilar")), ModoDeathAction.PILAR);
        if (pillarsFile.exists()) {
            Bukkit.getScheduler().runTask(plugin, () -> restorePillars(null));
        }
    }

    public boolean isPilaresActive() { return pilaresActive; }

    public String pilaresWorldName() { return pilaresWorld; }

    public String pilaresWorldDisplay() {
        if (pilaresWorld != null && !pilaresWorld.isBlank()) return pilaresWorld;
        String event = plugin.entrada().eventWorldName();
        return event != null ? event : "?";
    }

    public World pilaresWorld() {
        if (pilaresWorld != null && !pilaresWorld.isBlank()) return Bukkit.getWorld(pilaresWorld.trim());
        return plugin.entrada().eventWorld();
    }

    public int getPilaresHeight() { return pilaresHeight; }
    public int getPilaresSpacing() { return pilaresSpacing; }
    public int getPilaresInterval() { return pilaresInterval; }
    public ModoDeathAction getDeathAction() { return deathAction; }

    public Location getSpectatorSpot() { return spectatorSpot; }
    public String deathActionLabel() { return plugin.menus().text("modo-morte-" + deathAction.getKey()); }

    public void setPilaresWorld(String name) {
        pilaresWorld = name == null ? "" : name.trim();
        save();
    }

    public void setPilaresHeight(int value) {
        pilaresHeight = clamp(value, 3, 64);
        save();
    }

    public void setPilaresSpacing(int value) {
        pilaresSpacing = clamp(value, 4, 32);
        save();
    }

    public void setPilaresInterval(int value) {
        pilaresInterval = clamp(value, 1, 60);
        save();
    }

    public void setDeathAction(ModoDeathAction action) {
        deathAction = action == null ? ModoDeathAction.PILAR : action;
        save();
    }

    public ModoDeathAction cycleDeathAction() {
        setDeathAction(deathAction.next());
        return deathAction;
    }

    public int activePlayerCount() {
        return aliveParticipants().size();
    }

    public int activeStaffCount() {
        int count = 0;
        for (UUID id : staffModes.keySet()) {
            Player player = Bukkit.getPlayer(id);
            if (player != null && player.isOnline()) count++;
        }
        return count;
    }

    public int activeEliminatedCount() {
        int count = 0;
        for (UUID id : eliminated) {
            Player player = Bukkit.getPlayer(id);
            if (player != null && player.isOnline()) count++;
        }
        return count;
    }

    public List<Player> candidates() {
        List<Player> list = new ArrayList<>();
        for (Player player : plugin.players().eventPlayers()) {
            if (player.isOp()) continue;
            if (player.getGameMode() == GameMode.SPECTATOR
                    || player.getGameMode() == GameMode.CREATIVE
                    || player.isDead()) continue;
            list.add(player);
        }
        return list;
    }

    public List<Player> staffCandidates() {
        List<Player> list = new ArrayList<>();
        for (Player player : plugin.players().eventPlayers()) {
            if (!player.isOp() || player.isDead()) continue;
            list.add(player);
        }
        return list;
    }

    public boolean isParticipant(Player player) {
        if (!pilaresActive || !matchStarted || player == null) return false;
        World world = activeWorldName == null ? null : Bukkit.getWorld(activeWorldName);
        if (world == null || !player.getWorld().equals(world)) return false;
        for (Slot slot : slots) {
            if (slot.id().equals(player.getUniqueId())) return true;
        }
        return false;
    }

    public boolean handleDeath(Player player) {
        if (!isParticipant(player)) return false;
        if (deathAction == ModoDeathAction.PILAR) return true;
        if (!eliminated.add(player.getUniqueId())) return true;
        String message = plugin.messages().msg("jogador-eliminado",
                "jogador", player.getName(),
                "restantes", String.valueOf(aliveParticipants().size()));
        sendToAll(message);
        checkWinner();
        plugin.refreshMenus();
        return true;
    }

    public boolean shouldSpectate(Player player) {
        return pilaresActive && matchStarted
                && deathAction == ModoDeathAction.ESPECTADOR && isParticipant(player);
    }

    public Location respawnLocation(Player player) {
        if (!pilaresActive || !matchStarted || player == null) return null;
        World world = activeWorldName == null ? null : Bukkit.getWorld(activeWorldName);
        if (world == null) return null;
        Slot slot = slotOf(player.getUniqueId());
        if (slot == null) return null;

        if (deathAction == ModoDeathAction.EVENTO) {
            Location back = plugin.entrada().destination();
            if (back == null) back = plugin.entrada().outsideWorldSpawn();
            if (back == null) back = world.getSpawnLocation();
            if (plugin.entrada().isEventWorld(back.getWorld()) && !plugin.entrada().canEnter(player)) {
                Location outside = plugin.entrada().outsideWorldSpawn();
                if (outside != null) back = outside;
            }
            return back;
        }
        if (deathAction == ModoDeathAction.LOBBY) {
            Location outside = plugin.entrada().outsideWorldSpawn();
            return outside != null ? outside : world.getSpawnLocation();
        }
        if (deathAction == ModoDeathAction.ESPECTADOR && spectatorSpot != null
                && spectatorSpot.getWorld() != null) {
            return spectatorSpot.clone();
        }
        return pillarTop(world, slot);
    }

    public void startPillars(CommandSender sender) {
        if (pilaresActive) {
            plugin.messages().send(sender, "modo-pilares-ja-ativo");
            return;
        }
        World world = pilaresWorld();
        if (world == null) {
            plugin.messages().send(sender, "modo-mundo-invalido", "mundo", pilaresWorldDisplay());
            return;
        }
        if (plugin.barreira().isBackupBusy()) {
            plugin.messages().send(sender, "modo-barreira-ocupada");
            return;
        }
        List<Player> players = candidates();
        if (players.isEmpty()) {
            plugin.messages().send(sender, "modo-sem-jogadores");
            return;
        }
        List<Player> staff = staffCandidates();

        Location center;
        int baseY;
        if (sender instanceof Player staffSender && staffSender.getWorld().equals(world)) {
            center = staffSender.getLocation().clone();
            baseY = center.getBlockY();
        } else {
            Location spawn = world.getSpawnLocation();
            int x = spawn.getBlockX();
            int z = spawn.getBlockZ();
            baseY = world.getHighestBlockYAt(x, z) + 1;
            center = new Location(world, x + 0.5, baseY, z + 0.5);
        }
        baseY = Math.max(world.getMinHeight() + 1,
                Math.min(baseY, world.getMaxHeight() - pilaresHeight - 3));

        int side = (int) Math.ceil(Math.sqrt(players.size()));
        int topY = baseY + pilaresHeight - 1;
        int spacing = pilaresSpacing;
        int offset = (side - 1) * spacing / 2;

        List<Slot> layout = new ArrayList<>();
        List<String> backup = new ArrayList<>();
        backup.add(world.getName());
        for (int i = 0; i < players.size(); i++) {
            int row = i / side;
            int col = i % side;
            int x = center.getBlockX() + col * spacing - offset;
            int z = center.getBlockZ() + row * spacing - offset;
            layout.add(new Slot(players.get(i).getUniqueId(), x, z));
            for (int y = baseY; y <= topY; y++) {
                Block block = world.getBlockAt(x, y, z);
                backup.add(x + ";" + y + ";" + z + ";" + block.getBlockData().getAsString());
            }
        }

        try {
            plugin.getDataFolder().mkdirs();
            Files.write(pillarsFile.toPath(), backup, StandardCharsets.UTF_8);
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, "Não foi possível gravar o backup dos pilares", e);
            plugin.messages().send(sender, "modo-pilares-backup-erro");
            return;
        }

        double needed = Math.max(plugin.barreira().getInitial(),
                (side - 1) * (double) spacing + spacing * 2.0 + 16.0);
        previousBarreiraWorld = plugin.barreira().worldName();
        plugin.barreira().defineAt(center, needed, sender);
        world.getWorldBorder().setDamageAmount(0);

        pilaresActive = true;
        matchStarted = false;
        activeWorldName = world.getName();
        activeTopY = topY;
        pvpWorldName = world.getName();
        previousPvp = world.getPVP();
        world.setPVP(true);
        slots.clear();
        slots.addAll(layout);
        eliminated.clear();
        staffModes.clear();
        winnerAnnounced = false;

        plugin.messages().broadcast("modo-pilares-iniciado",
                "jogadores", String.valueOf(players.size()),
                "staff", String.valueOf(staff.size()),
                "mundo", world.getName(),
                "intervalo", String.valueOf(pilaresInterval));
        plugin.refreshMenus();

        if (buildTask != null) buildTask.cancel();
        final int startBaseY = baseY;
        final int startTopY = topY;
        final Location startCenter = center.clone();
        buildTask = new BukkitRunnable() {
            private int elapsed;

            @Override
            public void run() {
                if (plugin.barreira().isBackupBusy()) {
                    if (elapsed < 1200) {
                        elapsed += 5;
                        return;
                    }
                    cancel();
                    buildTask = null;
                    if (pilaresActive) {
                        plugin.messages().send(sender, "modo-barreira-ocupada");
                        stopActive();
                        plugin.refreshMenus();
                    }
                    return;
                }
                cancel();
                buildTask = null;
                if (!pilaresActive) return;
                modeBackupCaptured = plugin.getConfig().getBoolean("barreira.backup.ativar", true)
                        && plugin.barreira().hasBackup();
                buildPillars(world, layout, startBaseY, startTopY);
                plugin.barreira().reapplyDamage();
                beginMatch(world, layout, staff, startCenter, startTopY);
            }
        }.runTaskTimer(plugin, 5L, 5L);
    }

    public void stopPillars(CommandSender sender) {
        if (!pilaresActive) {
            plugin.messages().send(sender, "modo-pilares-nao-ativo");
            return;
        }
        stopActive();
        plugin.messages().broadcast("modo-pilares-parado");
        plugin.refreshMenus();
    }

    public void stopPillarsQuiet() {
        if (!pilaresActive) return;
        stopActive();
    }

    public void shutdown() {
        if (pilaresActive) {
            stopActive();
            return;
        }
        cancelTasks();
        pilaresActive = false;
    }

    private void beginMatch(World world, List<Slot> layout, List<Player> staff,
                            Location center, int topY) {
        if (!pilaresActive) return;
        matchStarted = true;
        countingDown = true;
        winnerAnnounced = false;

        int staffY = Math.min(topY + 10, world.getMaxHeight() - 2);
        Location staffSpot = new Location(world, center.getX(), staffY, center.getZ());
        spectatorSpot = staffSpot.clone();
        for (Player player : staff) {
            if (player == null || !player.isOnline()) continue;
            staffModes.put(player.getUniqueId(), player.getGameMode());
            player.setGameMode(GameMode.SPECTATOR);
            player.teleport(staffSpot);
        }

        for (Slot slot : layout) {
            Player player = Bukkit.getPlayer(slot.id());
            if (player == null || !player.isOnline()) continue;
            preparePlayer(player, pillarTop(world, slot));
            freeze(player);
        }

        startFreezeTask(world, layout);
        startCountdown(layout);
    }

    private void startFreezeTask(World world, List<Slot> layout) {
        if (freezeTask != null) freezeTask.cancel();
        freezeTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (!pilaresActive || !countingDown) return;
            for (Slot slot : layout) {
                Player player = Bukkit.getPlayer(slot.id());
                if (player == null || !player.isOnline() || !player.getWorld().equals(world)) continue;
                Location target = pillarTop(world, slot);
                if (player.getLocation().distanceSquared(target) > 0.25) player.teleport(target);
            }
        }, 1L, 2L);
    }

    private void startCountdown(List<Slot> layout) {
        if (countdownTask != null) countdownTask.cancel();
        countdownTask = new BukkitRunnable() {
            private int second;

            @Override
            public void run() {
                if (!pilaresActive) {
                    cancel();
                    countdownTask = null;
                    return;
                }
                if (second < COUNTDOWN_SECONDS) {
                    second++;
                    for (Slot slot : layout) {
                        Player player = Bukkit.getPlayer(slot.id());
                        if (player == null || !player.isOnline()) continue;
                        player.sendTitle(
                                plugin.messages().msg("modo-contagem-titulo", "numero", String.valueOf(second)),
                                plugin.messages().msg("modo-contagem-subtitulo"),
                                0, 25, 5);
                        player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING,
                                1f, 1f + second * 0.1f);
                    }
                    return;
                }
                cancel();
                countdownTask = null;
                countingDown = false;
                if (freezeTask != null) {
                    freezeTask.cancel();
                    freezeTask = null;
                }
                for (Slot slot : layout) {
                    Player player = Bukkit.getPlayer(slot.id());
                    if (player == null || !player.isOnline()) continue;
                    unfreeze(player);
                    player.sendTitle(
                            plugin.messages().msg("modo-contagem-boa-sorte"),
                            plugin.messages().msg("modo-contagem-boa-sorte-subtitulo"),
                            5, 40, 10);
                    player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.2f);
                }
                startItemTask();
            }
        }.runTaskTimer(plugin, 0L, 20L);
    }

    private void freeze(Player player) {
        player.setWalkSpeed(0f);
        player.setFlySpeed(0f);
        player.setInvulnerable(true);
        player.setFallDistance(0);
    }

    private void unfreeze(Player player) {
        player.setWalkSpeed(0.2f);
        player.setFlySpeed(0.1f);
        player.setInvulnerable(false);
        player.setFallDistance(0);
    }

    private void stopActive() {
        pilaresActive = false;
        matchStarted = false;
        countingDown = false;
        cancelTasks();

        World world = activeWorldName == null ? null : Bukkit.getWorld(activeWorldName);
        if (world != null) {
            Location back = plugin.entrada().destination();
            if (back == null) back = plugin.entrada().outsideWorldSpawn();
            if (back == null) back = world.getSpawnLocation();
            for (Slot slot : new ArrayList<>(slots)) {
                Player player = Bukkit.getPlayer(slot.id());
                if (player == null || !player.isOnline()) continue;
                unfreeze(player);
                if (player.getGameMode() == GameMode.SPECTATOR && eliminated.contains(slot.id())) {
                    player.setGameMode(GameMode.SURVIVAL);
                    player.setAllowFlight(false);
                    player.setFlying(false);
                }
                if (!player.getWorld().equals(world)) continue;
                Location target = back;
                if (plugin.entrada().isEventWorld(target.getWorld())
                        && !plugin.entrada().canEnter(player)) {
                    Location outside = plugin.entrada().outsideWorldSpawn();
                    if (outside != null) target = outside;
                }
                player.teleport(target);
            }
        }

        for (Map.Entry<UUID, GameMode> entry : new HashMap<>(staffModes).entrySet()) {
            Player player = Bukkit.getPlayer(entry.getKey());
            if (player == null || !player.isOnline()) continue;
            GameMode previous = entry.getValue();
            player.setGameMode(previous);
            if (previous != GameMode.CREATIVE && previous != GameMode.SPECTATOR) {
                player.setAllowFlight(false);
                player.setFlying(false);
            }
            if (world != null && player.getWorld().equals(world)) {
                Location back = plugin.entrada().destination();
                if (back == null) back = plugin.entrada().outsideWorldSpawn();
                if (back == null) back = world.getSpawnLocation();
                player.teleport(back);
            }
        }

        restorePillars(world);
        if (world != null && plugin.barreira().world().equals(world)) {
            plugin.barreira().resetQuiet(modeBackupCaptured);
        }
        modeBackupCaptured = false;
        plugin.barreira().setWorldName(previousBarreiraWorld);
        previousBarreiraWorld = null;
        if (previousPvp != null && pvpWorldName != null) {
            World pvpWorld = Bukkit.getWorld(pvpWorldName);
            if (pvpWorld != null) pvpWorld.setPVP(previousPvp);
        }
        previousPvp = null;
        pvpWorldName = null;
        activeTopY = 0;
        spectatorSpot = null;

        slots.clear();
        eliminated.clear();
        staffModes.clear();
        winnerAnnounced = false;
        activeWorldName = null;
    }

    private void cancelTasks() {
        if (buildTask != null) {
            buildTask.cancel();
            buildTask = null;
        }
        if (itemTask != null) {
            itemTask.cancel();
            itemTask = null;
        }
        if (countdownTask != null) {
            countdownTask.cancel();
            countdownTask = null;
        }
        if (freezeTask != null) {
            freezeTask.cancel();
            freezeTask = null;
        }
    }

    private void buildPillars(World world, List<Slot> layout, int baseY, int topY) {
        BlockData bedrock = Material.BEDROCK.createBlockData();
        for (Slot slot : layout) {
            for (int y = baseY; y <= topY; y++) {
                world.getBlockAt(slot.x(), y, slot.z()).setBlockData(bedrock, false);
            }
        }
    }

    private void preparePlayer(Player player, Location target) {
        player.closeInventory();
        if (player.isInsideVehicle()) player.leaveVehicle();
        if (player.getGameMode() == GameMode.SPECTATOR) {
            player.setGameMode(GameMode.SURVIVAL);
        }
        if (plugin.getConfig().getBoolean("modos.pilares.limpar-inventario", true)) {
            player.getInventory().clear();
            player.getInventory().setArmorContents(new ItemStack[4]);
            player.getInventory().setItemInOffHand(null);
        }
        for (org.bukkit.potion.PotionEffect effect : new ArrayList<>(player.getActivePotionEffects())) {
            player.removePotionEffect(effect.getType());
        }
        player.setGameMode(GameMode.SURVIVAL);
        player.setFlying(false);
        player.setAllowFlight(false);
        player.setGliding(false);
        player.setFallDistance(0);
        player.setFireTicks(0);
        player.setHealth(player.getMaxHealth());
        player.setFoodLevel(20);
        player.setSaturation(20f);
        player.teleport(target);
    }

    private void startItemTask() {
        if (itemTask != null) itemTask.cancel();
        long ticks = Math.max(1, pilaresInterval) * 20L;
        itemTask = Bukkit.getScheduler().runTaskTimer(plugin, this::giveItems, ticks, ticks);
    }

    private void giveItems() {
        if (!pilaresActive) return;
        World world = activeWorldName == null ? null : Bukkit.getWorld(activeWorldName);
        if (world == null) return;
        for (Slot slot : new ArrayList<>(slots)) {
            Player player = Bukkit.getPlayer(slot.id());
            if (player == null || !player.isOnline()) continue;
            if (!player.getWorld().equals(world)) continue;
            if (player.getGameMode() == GameMode.SPECTATOR || player.isDead()) continue;
            giveRandomItem(player);
        }
    }

    private void giveRandomItem(Player player) {
        if (RANDOM_ITEMS.isEmpty()) return;
        Material material = RANDOM_ITEMS.get(ThreadLocalRandom.current().nextInt(RANDOM_ITEMS.size()));
        ItemStack item = new ItemStack(material, 1);
        var leftover = player.getInventory().addItem(item);
        for (ItemStack rest : leftover.values()) {
            player.getWorld().dropItemNaturally(player.getLocation(), rest);
        }
    }

    private Slot slotOf(UUID id) {
        for (Slot slot : slots) {
            if (slot.id().equals(id)) return slot;
        }
        return null;
    }

    private Location pillarTop(World world, Slot slot) {
        return new Location(world, slot.x() + 0.5, activeTopY + 1, slot.z() + 0.5);
    }

    private List<Player> aliveParticipants() {
        List<Player> list = new ArrayList<>();
        if (!matchStarted) return list;
        World world = activeWorldName == null ? null : Bukkit.getWorld(activeWorldName);
        if (world == null) return list;
        for (Slot slot : slots) {
            if (eliminated.contains(slot.id())) continue;
            Player player = Bukkit.getPlayer(slot.id());
            if (player != null && player.isOnline() && player.getWorld().equals(world)) list.add(player);
        }
        return list;
    }

    private void checkWinner() {
        if (!pilaresActive || winnerAnnounced || slots.size() < 2) return;
        List<Player> alive = aliveParticipants();
        if (alive.size() != 1) return;
        winnerAnnounced = true;
        Player winner = alive.get(0);
        String message = plugin.messages().msg("modo-vencedor", "jogador", winner.getName());
        String title = plugin.messages().msg("modo-vencedor-titulo", "jogador", winner.getName());
        String subtitle = plugin.messages().msg("modo-vencedor-subtitulo");
        boolean todos = plugin.getConfig().getBoolean("mensagens.vencedor-todos", true);
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (todos || plugin.entrada().isEventWorld(player.getWorld())) {
                player.sendMessage(message);
                player.sendTitle(title, subtitle, 10, 80, 20);
            }
        }
        Bukkit.getConsoleSender().sendMessage(message);
    }

    private void sendToAll(String message) {
        for (Player player : Bukkit.getOnlinePlayers()) player.sendMessage(message);
        Bukkit.getConsoleSender().sendMessage(message);
    }

    private void restorePillars(World world) {
        if (!pillarsFile.exists()) return;
        try {
            List<String> lines = Files.readAllLines(pillarsFile.toPath(), StandardCharsets.UTF_8);
            World target = world;
            if (!lines.isEmpty()) {
                World found = Bukkit.getWorld(lines.get(0).trim());
                if (found != null) target = found;
            }
            if (target == null) {
                plugin.getLogger().warning("[pEventos] O mundo dos pilares não está carregado; backup mantido.");
                return;
            }
            for (int i = 1; i < lines.size(); i++) {
                String[] parts = lines.get(i).split(";", 4);
                if (parts.length < 4) continue;
                try {
                    BlockData data = Bukkit.createBlockData(parts[3]);
                    target.getBlockAt(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]),
                            Integer.parseInt(parts[2])).setBlockData(data, false);
                } catch (IllegalArgumentException ignored) {
                }
            }
            Files.deleteIfExists(pillarsFile.toPath());
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, "Não foi possível restaurar os pilares", e);
        }
    }

    private int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(value, max));
    }

    private void save() {
        yaml.set("pilares.mundo", pilaresWorld == null ? "" : pilaresWorld);
        yaml.set("pilares.altura", pilaresHeight);
        yaml.set("pilares.espacamento", pilaresSpacing);
        yaml.set("pilares.intervalo", pilaresInterval);
        yaml.set("pilares.morte", deathAction.getKey());
        try {
            plugin.getDataFolder().mkdirs();
            yaml.save(file);
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, "Não foi possível salvar o modos.yml", e);
        }
    }
}
