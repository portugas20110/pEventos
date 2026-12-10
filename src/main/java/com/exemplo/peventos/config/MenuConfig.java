package com.exemplo.peventos.config;

import com.exemplo.peventos.PEventos;
import org.bukkit.Material;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;






public final class MenuConfig {

    private final PEventos plugin;
    private final YamlFile file;
    private final Set<String> warned = new HashSet<>();

    public MenuConfig(PEventos plugin) {
        this.plugin = plugin;
        this.file = new YamlFile(plugin, "menus.yml");
    }

    public void reload() {
        file.reload();
        warned.clear();
    }

    
    public String title(String key) {
        return format("titulos." + key);
    }

    
    public String text(String key, String... pairs) {
        return format("textos." + key, pairs);
    }

    
    public String name(String item, String... pairs) {
        return format("itens." + item + ".nome", pairs);
    }

    
    public List<String> lore(String item, String... pairs) {
        List<String> result = new ArrayList<>();
        for (String line : file.getStringList("itens." + item + ".descricao")) {
            result.add(plugin.messages().format(line, pairs));
        }
        return result;
    }

    
    public Material material(String item) {
        return resolve("itens." + item + ".material");
    }

    
    public Material decoration(String key) {
        return resolve("decoracao." + key);
    }

    private String format(String path, String... pairs) {
        String raw = file.getString(path);
        if (raw == null) raw = "&cTexto ausente: " + path;
        return plugin.messages().format(raw, pairs);
    }

    private Material resolve(String path) {
        Material material = parse(file.getString(path));
        if (material == null) {
            if (warned.add(path)) {
                plugin.getLogger().warning("menus.yml: material inválido em '" + path + "' ("
                        + file.getString(path) + "). Usando o padrão.");
            }
            material = parse(file.getDefaultString(path));
        }
        return material != null ? material : Material.BARRIER;
    }

    private Material parse(String name) {
        if (name == null) return null;
        Material material = Material.matchMaterial(name.trim());
        return (material != null && material.isItem() && !material.isAir()) ? material : null;
    }
}
