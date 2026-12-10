package com.exemplo.peventos.manager;

import com.exemplo.peventos.PEventos;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.UUID;

public final class WhitelistManager {

    private final PEventos plugin;

    public WhitelistManager(PEventos plugin) {
        this.plugin = plugin;
    }

    private String nameOf(OfflinePlayer player) {
        return player.getName() == null ? player.getUniqueId().toString() : player.getName();
    }

    public boolean isAllowed(OfflinePlayer player) {
        return plugin.entrada().isAllowed(player.getUniqueId());
    }

    public void permit(CommandSender sender, OfflinePlayer target) {
        if (isAllowed(target)) {
            plugin.messages().send(sender, "whitelist-ja-permitido", "jogador", nameOf(target));
            return;
        }
        plugin.state().addTempWhitelist(target.getUniqueId());
        plugin.messages().send(sender, "whitelist-permitido", "jogador", nameOf(target));
    }

    public void remove(CommandSender sender, OfflinePlayer target) {
        if (!isAllowed(target)) {
            plugin.messages().send(sender, "whitelist-nao-estava", "jogador", nameOf(target));
            return;
        }
        plugin.state().removeTempWhitelist(target.getUniqueId());
        kickFromEventIfNeeded(target);
        plugin.messages().send(sender, "whitelist-removido", "jogador", nameOf(target));
    }

    public int clearTemp(CommandSender sender) {
        int count = 0;
        for (UUID uuid : new ArrayList<>(plugin.state().tempWhitelist())) {
            kickFromEventIfNeeded(Bukkit.getOfflinePlayer(uuid));
            count++;
        }
        plugin.state().clearTempWhitelist();
        plugin.messages().send(sender, "whitelist-temp-limpa", "quantidade", String.valueOf(count));
        return count;
    }

    private void kickFromEventIfNeeded(OfflinePlayer target) {
        if (plugin.entrada().isOpen()) return;
        if (!plugin.getConfig().getBoolean("whitelist-temporaria.expulsar-ao-remover")) return;
        Player online = target.getPlayer();
        if (online == null || TimeManager.isStaff(online)) return;
        if (!plugin.entrada().isEventWorld(online.getWorld())) return;
        Location destino = plugin.entrada().outsideWorldSpawn();
        if (destino != null) online.teleport(destino);
        plugin.messages().send(online, "whitelist-kick");
    }
}