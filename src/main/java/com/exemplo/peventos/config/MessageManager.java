package com.exemplo.peventos.config;

import com.exemplo.peventos.PEventos;
import com.exemplo.peventos.manager.TimeManager;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.regex.Matcher;
import java.util.regex.Pattern;









public final class MessageManager {

    private static final Pattern HEX = Pattern.compile("&#([A-Fa-f0-9]{6})");

    private final PEventos plugin;
    private final YamlFile file;

    public MessageManager(PEventos plugin) {
        this.plugin = plugin;
        this.file = new YamlFile(plugin, "mensagens.yml");
    }

    public void reload() {
        file.reload();
    }

    
    public String color(String text) {
        if (text == null) return "";
        Matcher matcher = HEX.matcher(text);
        StringBuilder sb = new StringBuilder();
        while (matcher.find()) {
            String hex = net.md_5.bungee.api.ChatColor.of("#" + matcher.group(1)).toString();
            matcher.appendReplacement(sb, Matcher.quoteReplacement(hex));
        }
        matcher.appendTail(sb);
        return ChatColor.translateAlternateColorCodes('&', sb.toString());
    }

    
    public String prefix() {
        String raw = file.getString("prefixo");
        return color(raw == null ? "" : raw);
    }

    public String format(String raw, String... pairs) {
        String prefix = file.getString("prefixo");
        String result = raw.replace("{prefixo}", prefix == null ? "" : prefix);
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            result = result.replace("{" + pairs[i] + "}", pairs[i + 1]);
        }
        return color(result);
    }

    
    public String msg(String key, String... pairs) {
        String raw = file.getString(key);
        if (raw == null) raw = "{prefixo}&cMensagem ausente: " + key;
        return format(raw, pairs);
    }

    public void send(CommandSender target, String key, String... pairs) {
        target.sendMessage(msg(key, pairs));
    }

    



    public void broadcast(String key, String... pairs) {
        String message = msg(key, pairs);
        boolean onlyEventWorld = plugin.getConfig().getBoolean("mensagens.apenas-mundo-evento", true);
        boolean staffAlways = plugin.getConfig().getBoolean("mensagens.staff-recebe-sempre", true);
        
        boolean filter = onlyEventWorld
                && plugin.entrada() != null
                && plugin.entrada().eventWorldName() != null;

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (filter
                    && !plugin.entrada().isEventWorld(player.getWorld())
                    && !(staffAlways && TimeManager.isStaff(player))) {
                continue;
            }
            player.sendMessage(message);
        }
        Bukkit.getConsoleSender().sendMessage(message);
    }

    /** Anúncio restrito ao mundo configurado, sem a exceção de staff de fora. */
    public void broadcastEventWorld(String key, String... pairs) {
        String message = msg(key, pairs);
        if (plugin.entrada() == null) return;
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (plugin.entrada().isEventWorld(player.getWorld())) {
                player.sendMessage(message);
            }
        }
    }

    public void broadcastAll(String key, String... pairs) {
        String message = msg(key, pairs);
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.sendMessage(message);
        }
        Bukkit.getConsoleSender().sendMessage(message);
    }
}