package com.exemplo.peventos.manager;

import com.exemplo.peventos.PEventos;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.UUID;







public final class EntradaManager {

    private static final String PLACEHOLDER = "COLOQUE_AQUI";
    private static final String KEY_CLOSED = "entrada-fechada";

    private final PEventos plugin;

    public EntradaManager(PEventos plugin) {
        this.plugin = plugin;
    }

    

    
    public boolean isOpen() {
        return !plugin.state().isFlag(KEY_CLOSED);
    }

    public void open() {
        plugin.state().setFlag(KEY_CLOSED, false);
        plugin.messages().broadcast("entrada-aberta");
    }

    public void close() {
        plugin.state().setFlag(KEY_CLOSED, true);
        plugin.messages().broadcast("entrada-fechada");
    }

    
    public boolean isAllowed(UUID uuid) {
        return plugin.state().tempWhitelist().contains(uuid);
    }

    

    
    public String eventWorldName() {
        for (String key : new String[]{"mundo-evento", "anuncio.multiverse.nome-mundo"}) {
            String value = plugin.getConfig().getString(key);
            if (value != null && !value.isBlank() && !value.trim().equalsIgnoreCase(PLACEHOLDER)) {
                return value.trim();
            }
        }
        return null;
    }

    public World eventWorld() {
        String name = eventWorldName();
        return name == null ? null : Bukkit.getWorld(name);
    }

    public boolean isEventWorld(World world) {
        String name = eventWorldName();
        return world != null && name != null && world.getName().equalsIgnoreCase(name);
    }

    
    public boolean canEnter(Player player) {
        if (!plugin.getConfig().getBoolean("entrada.bloquear-mundo")) return true;
        if (isOpen()) return true;
        return TimeManager.isStaff(player) || isAllowed(player.getUniqueId());
    }

    



    public Location outsideWorldSpawn() {
        for (World world : Bukkit.getWorlds()) {
            if (!isEventWorld(world)) return world.getSpawnLocation();
        }
        return Bukkit.getWorlds().isEmpty() ? null : Bukkit.getWorlds().get(0).getSpawnLocation();
    }

    
    public Location destination() {
        World world = eventWorld();
        if (world == null) return null;
        Location spawn = plugin.state().getSpawn();
        if (spawn != null && spawn.getWorld() != null && spawn.getWorld().equals(world)) return spawn;
        return world.getSpawnLocation();
    }
}