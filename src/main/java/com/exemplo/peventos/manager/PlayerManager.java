package com.exemplo.peventos.manager;

import com.exemplo.peventos.PEventos;
import com.exemplo.peventos.model.EventoOption;
import com.exemplo.peventos.model.EventoTeam;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.HashSet;






public final class PlayerManager {

    private final PEventos plugin;
    private final Map<UUID, String> eliminated = new LinkedHashMap<>();
    private boolean winnerAnnounced;

    public PlayerManager(PEventos plugin) {
        this.plugin = plugin;
    }

    

    
    public boolean isParticipant(Player player) {
        if (!plugin.entrada().isEventWorld(player.getWorld())) return false;
        Set<String> modes = new HashSet<>();
        for (String mode : plugin.getConfig().getStringList("participantes.modos")) {
            modes.add(mode.toUpperCase(Locale.ROOT));
        }
        return modes.contains(player.getGameMode().name());
    }

    
    public List<Player> participants() {
        List<Player> list = new ArrayList<>();
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (isParticipant(player)) {
                list.add(player);
            }
        }
        return list;
    }

    
    public List<Player> alive() {
        List<Player> list = new ArrayList<>();
        for (Player player : participants()) {
            if (!eliminated.containsKey(player.getUniqueId())) list.add(player);
        }
        return list;
    }

    public List<Player> aliveContestants() {
        List<Player> list = new ArrayList<>();
        for (Player player : alive()) {
            if (!player.isOp()) list.add(player);
        }
        return list;
    }

    public boolean isEliminated(UUID uuid) {
        return eliminated.containsKey(uuid);
    }

    
    public Map<UUID, String> eliminatedEntries() {
        return new LinkedHashMap<>(eliminated);
    }

    public Collection<String> eliminatedNames() {
        return new ArrayList<>(eliminated.values());
    }

    

    @SuppressWarnings("deprecation")
    private void heal(Player player) {
        player.setHealth(player.getMaxHealth());
        player.setFoodLevel(20);
        player.setSaturation(20f);
        player.setFireTicks(0);
    }

    public void healAll(CommandSender sender) {
        for (Player player : participants()) heal(player);
        plugin.messages().send(sender, "curados");
    }

    



    public List<Player> eventPlayers() {
        List<Player> list = new ArrayList<>();
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (plugin.entrada().isEventWorld(player.getWorld())) list.add(player);
        }
        return list;
    }

    
    public void teleportAllToSpawn(CommandSender sender) {
        Location spawn = plugin.state().getSpawn();
        if (spawn == null) {
            plugin.messages().send(sender, "spawn-nao-definido");
            return;
        }
        int count = 0;
        for (Player player : eventPlayers()) {
            player.teleport(spawn);
            count++;
        }
        plugin.messages().send(sender, "teleportados-spawn", "quantidade", String.valueOf(count));
    }

    
    public void teleportAllTo(CommandSender sender, Location target) {
        int count = 0;
        for (Player player : eventPlayers()) {
            if (sender instanceof Player p && p.equals(player)) continue;
            if (player.isInsideVehicle()) player.leaveVehicle();
            boolean ok = player.teleport(target);
            if (ok) count++;
        }
        plugin.messages().send(sender, "teleportados-todos", "quantidade", String.valueOf(count));
    }

    public void clearInventories(CommandSender sender) {
        List<Player> list = participants();
        for (Player player : list) {
            player.getInventory().clear();
            player.getInventory().setArmorContents(new ItemStack[4]);
            plugin.teams().reapplyArmor(player);
        }
        plugin.messages().send(sender, "inventarios-limpos", "quantidade", String.valueOf(list.size()));
    }

    public void listAlive(CommandSender sender) {
        List<String> names = new ArrayList<>();
        for (Player player : aliveContestants()) names.add(player.getName());
        plugin.messages().send(sender, "vivos-lista",
                "quantidade", String.valueOf(names.size()),
                "lista", names.isEmpty() ? "-" : String.join(", ", names),
                "eliminados", eliminated.isEmpty() ? "-" : String.join(", ", eliminated.values()));
    }

    

    
    public void eliminate(Player player) {
        if (eliminated.put(player.getUniqueId(), player.getName()) != null) return;
        plugin.messages().broadcast("jogador-eliminado",
                "jogador", player.getName(),
                "restantes", String.valueOf(aliveContestants().size()));
        checkWinner();
        plugin.refreshMenus();
    }

    private void checkWinner() {
        if (winnerAnnounced) return;
        List<Player> alive = aliveContestants();
        if (plugin.teams().isActive()) {
            int blue = 0;
            int red = 0;
            for (Player player : alive) {
                EventoTeam team = plugin.teams().getTeam(player);
                if (team == EventoTeam.AZUL) blue++;
                else if (team == EventoTeam.VERMELHO) red++;
            }
            if (blue > 0 && red == 0) winTeam(EventoTeam.AZUL);
            else if (red > 0 && blue == 0) winTeam(EventoTeam.VERMELHO);
        } else if (alive.size() == 1) {
            Player winner = alive.get(0);
            winnerAnnounced = true;
            announceWinner(
                    plugin.messages().msg("vencedor-jogador", "jogador", winner.getName()),
                    plugin.messages().msg("vencedor-titulo", "jogador", winner.getName()),
                    plugin.messages().msg("vencedor-subtitulo"));
        }
    }

    private void winTeam(EventoTeam team) {
        winnerAnnounced = true;
        String name = plugin.teams().teamName(team);
        announceWinner(
                plugin.messages().msg("vencedor-time", "time", name),
                plugin.messages().msg("vencedor-time-titulo", "time", name),
                plugin.messages().msg("vencedor-time-subtitulo"));
    }

    private void announceWinner(String message, String title, String subtitle) {
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.sendMessage(message);
            player.sendTitle(title, subtitle, 10, 80, 20);
        }
        Bukkit.getConsoleSender().sendMessage(message);
    }


    public void revive(Player player) {
        eliminated.remove(player.getUniqueId());
        winnerAnnounced = false;
        if (player.isDead()) {
            scheduleFinishRevive(player.getUniqueId(), 5);
            return;
        }
        finishRevive(player);
    }

    private void scheduleFinishRevive(UUID uuid, int attempts) {
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            Player online = Bukkit.getPlayer(uuid);
            if (online == null) return;
            if (online.isDead()) {
                if (attempts > 0) scheduleFinishRevive(uuid, attempts - 1);
                return;
            }
            finishRevive(online);
        }, 10L);
    }

    private void finishRevive(Player player) {
        eliminated.remove(player.getUniqueId());
        plugin.state().incrementReviveCount(player.getUniqueId());
        player.setGameMode(GameMode.SURVIVAL);
        heal(player);
        Location spawn = plugin.state().getSpawn();
        if (spawn == null) spawn = plugin.entrada().destination();
        if (spawn != null) {
            player.teleport(spawn);
        }
        plugin.teams().handleJoin(player);
        plugin.messages().send(player, "voce-revivido");
        plugin.refreshMenus();
    }

    
    public void reviveAll(boolean announce) {
        int count = eliminated.size();
        winnerAnnounced = false;
        for (UUID uuid : new ArrayList<>(eliminated.keySet())) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) {
                revive(player);
            }
        }
        eliminated.clear();
        if (announce) plugin.messages().broadcast("todos-revividos", "quantidade", String.valueOf(count));
    }

    
    public void reviveByName(CommandSender sender, String name) {
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) {
            revive(online);
            plugin.messages().send(sender, "revivido-jogador", "jogador", online.getName());
            return;
        }
        for (Map.Entry<UUID, String> entry : new ArrayList<>(eliminated.entrySet())) {
            if (entry.getValue().equalsIgnoreCase(name)) {
                eliminated.remove(entry.getKey());
                plugin.messages().send(sender, "revivido-offline", "jogador", entry.getValue());
                return;
            }
        }
        plugin.messages().send(sender, "jogador-nao-encontrado", "jogador", name);
    }

    
    public boolean eliminationEnabled() {
        return plugin.state().isEnabled(EventoOption.ELIMINACAO);
    }
}