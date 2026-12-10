package com.exemplo.peventos.manager;

import com.exemplo.peventos.PEventos;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;






public final class VisibilidadeManager {

    private static final String KEY_ALL = "esconder-todos";
    private static final String[] LOCATOR_RULES = {"locatorBar", "locator_bar"};

    private final PEventos plugin;
    
    private final Map<UUID, Set<UUID>> hiddenByUs = new HashMap<>();

    public VisibilidadeManager(PEventos plugin) {
        this.plugin = plugin;
    }

    

    public boolean isHideAll() {
        return plugin.state().isFlag(KEY_ALL);
    }

    public void setHideAll(boolean on) {
        plugin.state().setFlag(KEY_ALL, on);
        refreshVisibility();
    }

    
    public void refreshVisibility() {
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            for (Player target : Bukkit.getOnlinePlayers()) {
                if (viewer != target) update(viewer, target);
            }
        }
    }

    private void update(Player viewer, Player target) {
        boolean staffSees = plugin.getConfig().getBoolean("esconder.staff-ve-todos");
        boolean staffVisible = plugin.getConfig().getBoolean("esconder.staff-aparece-para-todos", true);
        boolean inEvent = inEvent(viewer) && inEvent(target);
        
        boolean hide = isHideAll() && inEvent
                && !(staffSees && TimeManager.isStaff(viewer))
                && !(staffVisible && TimeManager.isStaff(target));
        Set<UUID> set = hiddenByUs.computeIfAbsent(viewer.getUniqueId(), k -> new HashSet<>());
        if (hide && set.add(target.getUniqueId())) {
            viewer.hidePlayer(plugin, target);
        } else if (!hide && set.remove(target.getUniqueId())) {
            viewer.showPlayer(plugin, target);
        }
    }

    private boolean inEvent(Player player) {
        return plugin.entrada().isEventWorld(player.getWorld());
    }

    

    public void refreshNicks() {
        plugin.teams().refreshIdentities();
    }

    

    
    @SuppressWarnings("deprecation")
    public Boolean locatorBar() {
        World world = plugin.entrada().eventWorld();
        if (world == null) return null;
        try {
            for (String rule : LOCATOR_RULES) {
                String value = world.getGameRuleValue(rule);
                if (value != null) return Boolean.parseBoolean(value);
            }
        } catch (Throwable ignored) {
            
        }
        return null;
    }

    
    @SuppressWarnings("deprecation")
    public boolean setLocatorBar(boolean on) {
        World world = plugin.entrada().eventWorld();
        if (world == null) return false;
        try {
            for (String rule : LOCATOR_RULES) {
                if (world.setGameRuleValue(rule, String.valueOf(on))) return true;
            }
        } catch (Throwable ignored) {
            return false;
        }
        return false;
    }

    

    public void handleJoin(Player player) {
        for (Player other : Bukkit.getOnlinePlayers()) {
            if (other == player) continue;
            update(player, other);
            update(other, player);
        }
    }

    
    public void handleWorldChange(Player player) {
        refreshVisibility();
    }

    public void handleQuit(Player player) {
        hiddenByUs.remove(player.getUniqueId());
        for (Set<UUID> set : hiddenByUs.values()) set.remove(player.getUniqueId());
    }

    
    public void disableAll() {
        plugin.state().setFlag(KEY_ALL, false);
        refreshVisibility();
    }

    
    public void shutdown() {
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            Set<UUID> set = hiddenByUs.get(viewer.getUniqueId());
            if (set == null) continue;
            for (UUID id : set) {
                Player target = Bukkit.getPlayer(id);
                if (target != null) viewer.showPlayer(plugin, target);
            }
        }
        hiddenByUs.clear();
    }
}
