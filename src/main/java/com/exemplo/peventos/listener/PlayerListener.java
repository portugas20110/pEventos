package com.exemplo.peventos.listener;

import com.exemplo.peventos.PEventos;
import com.exemplo.peventos.model.DeathAction;
import com.exemplo.peventos.model.EventoOption;
import com.exemplo.peventos.model.ModoDeathAction;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;





public final class PlayerListener implements Listener {

    private final PEventos plugin;

    public PlayerListener(PEventos plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        plugin.cooldown().handleJoin(player);
        plugin.visibilidade().handleJoin(player);
        plugin.teams().handleJoin(player);
        
        if (plugin.entrada().isEventWorld(player.getWorld())
                && plugin.players().isEliminated(player.getUniqueId())) {
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (!player.isOnline() || !plugin.entrada().isEventWorld(player.getWorld())) return;
                player.setGameMode(GameMode.SPECTATOR);
                Location spot = eliminatedSpot();
                if (spot != null) player.teleport(spot);
            });
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        plugin.cooldown().handleQuit(player);
        plugin.visibilidade().handleQuit(player);

        plugin.teams().handleQuit(player);
        plugin.anuncio().cancel(player.getUniqueId());
        plugin.pesquisa().cancel(player.getUniqueId());
    }

    
    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        Player player = event.getPlayer();
        if (plugin.entrada().isEventWorld(player.getWorld())) {
            plugin.teams().handleJoin(player);
        } else if (plugin.entrada().isEventWorld(event.getFrom())) {
            plugin.teams().handleQuit(player);
        }
        plugin.visibilidade().handleWorldChange(player);
        plugin.cooldown().handleWorldChange(player);
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();

        if (plugin.entrada().isEventWorld(player.getWorld())
                && plugin.state().isEnabled(EventoOption.MANTER_INVENTARIO)) {
            event.setKeepInventory(true);
            event.getDrops().clear();
        }

        plugin.teams().removeTaggedDrops(event.getDrops());
        if (plugin.modo().handleDeath(player)) return;
        if (!plugin.entrada().isEventWorld(player.getWorld())) return;
        if (!plugin.players().eliminationEnabled()) return;
        if (!plugin.players().isParticipant(player)) return;
        if (plugin.players().isEliminated(player.getUniqueId())) return;

        plugin.players().eliminate(player);
        if (plugin.state().getDeathAction() == DeathAction.KICK) {
            long delay = plugin.getConfig().getLong("eliminacao.kick-delay-ticks");
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (player.isOnline()) player.kickPlayer(plugin.messages().msg("kick-eliminado"));
            }, delay);
        }
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();

        Location modoRespawn = plugin.modo().respawnLocation(player);
        if (modoRespawn != null) {
            event.setRespawnLocation(modoRespawn);
            if (plugin.modo().shouldSpectate(player)) {
                Bukkit.getScheduler().runTask(plugin, () -> {
                    if (player.isOnline()) player.setGameMode(GameMode.SPECTATOR);
                });
            }
            return;
        }

        if (!plugin.entrada().isEventWorld(player.getWorld())) return;
        Location respawn = event.getRespawnLocation();
        if (respawn != null && plugin.entrada().isEventWorld(respawn.getWorld())
                && !plugin.entrada().canEnter(player)) {
            Location fora = plugin.entrada().outsideWorldSpawn();
            if (fora != null) event.setRespawnLocation(fora);
            return;
        }
        if (plugin.players().isEliminated(player.getUniqueId())
                && plugin.modo().getDeathAction() == ModoDeathAction.ESPECTADOR) {
            Location spot = plugin.modo().getSpectatorSpot();
            if (spot != null) event.setRespawnLocation(spot);
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (player.isOnline()) player.setGameMode(GameMode.SPECTATOR);
            });
        } else if (plugin.teams().isActive() && plugin.entrada().isEventWorld(player.getWorld())) {
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (player.isOnline()) plugin.teams().reapplyArmor(player);
            });
        }
    }

    
    private Location eliminatedSpot() {
        Location spot = plugin.state().getEliminatedSpawn();
        return spot != null ? spot : plugin.state().getSpawn();
    }
}