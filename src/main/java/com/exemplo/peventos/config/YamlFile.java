package com.exemplo.peventos.config;

import com.exemplo.peventos.PEventos;
import org.bukkit.configuration.Configuration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.logging.Level;








public final class YamlFile {

    private final PEventos plugin;
    private final String name;
    private final File file;
    private YamlConfiguration yaml = new YamlConfiguration();

    public YamlFile(PEventos plugin, String name) {
        this.plugin = plugin;
        this.name = name;
        this.file = new File(plugin.getDataFolder(), name);
        reload();
    }

    
    public void reload() {
        if (!file.exists()) {
            plugin.saveResource(name, false);
        }
        YamlConfiguration loaded = YamlConfiguration.loadConfiguration(file);
        InputStream in = plugin.getResource(name);
        if (in != null) {
            try (InputStreamReader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                loaded.setDefaults(YamlConfiguration.loadConfiguration(reader));
            } catch (IOException e) {
                plugin.getLogger().log(Level.WARNING, "Não foi possível ler os padrões de " + name, e);
            }
        }
        this.yaml = loaded;
    }

    
    public String getString(String path) {
        return yaml.getString(path);
    }

    
    public List<String> getStringList(String path) {
        return yaml.getStringList(path);
    }

    
    public String getDefaultString(String path) {
        Configuration defaults = yaml.getDefaults();
        return defaults == null ? null : defaults.getString(path);
    }
}
