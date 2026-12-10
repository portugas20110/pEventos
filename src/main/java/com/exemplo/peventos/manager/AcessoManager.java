package com.exemplo.peventos.manager;

import com.exemplo.peventos.PEventos;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.Plugin;

import java.util.regex.Pattern;






public final class AcessoManager {

    public static final String PANEL_PERMISSION = "eventos.painel";

    
    private static final Pattern SAFE_NAME = Pattern.compile("^[A-Za-z0-9_.\\-]{1,36}$");

    private final PEventos plugin;

    public AcessoManager(PEventos plugin) {
        this.plugin = plugin;
    }

    public boolean hasLuckPerms() {
        Plugin lp = Bukkit.getPluginManager().getPlugin("LuckPerms");
        return lp != null && lp.isEnabled();
    }

    
    public void change(CommandSender sender, String name, boolean group, boolean give) {
        if (!hasLuckPerms()) {
            plugin.messages().send(sender, "luckperms-ausente");
            return;
        }
        if (!SAFE_NAME.matcher(name).matches()) {
            plugin.messages().send(sender, "acesso-nome-invalido");
            return;
        }
        String key = "luckperms.comando-" + (group ? "grupo" : "jogador") + "-" + (give ? "dar" : "remover");
        String template = plugin.getConfig().getString(key);
        if (template == null || template.isBlank()) {
            plugin.messages().send(sender, "acesso-comando-ausente", "chave", key);
            return;
        }
        String command = template
                .replace("{jogador}", name)
                .replace("{grupo}", name)
                .replace("{permissao}", PANEL_PERMISSION);
        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command);
        plugin.messages().send(sender, give ? "acesso-concedido" : "acesso-removido", "nome", name);
    }
}
