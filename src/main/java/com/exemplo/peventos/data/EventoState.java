package com.exemplo.peventos.data;

import com.exemplo.peventos.PEventos;
import com.exemplo.peventos.model.DeathAction;
import com.exemplo.peventos.model.EventoOption;
import org.bukkit.Location;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.Map;
import java.util.logging.Level;







public final class EventoState {

    private final PEventos plugin;
    private final File file;
    private final YamlConfiguration data;
    private final Map<EventoOption, Boolean> values = new EnumMap<>(EventoOption.class);
    private DeathAction deathAction;

    public EventoState(PEventos plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "data.yml");
        this.data = YamlConfiguration.loadConfiguration(file);
        for (EventoOption option : EventoOption.values()) {
            values.put(option, data.getBoolean("estado." + option.getKey(), option.getDefaultValue()));
        }
        this.deathAction = DeathAction.fromKey(data.getString("eliminacao.acao"), DeathAction.ESPECTADOR);
    }

    

    public boolean isEnabled(EventoOption option) {
        return values.get(option);
    }

    
    public void set(EventoOption option, boolean value) {
        if (values.get(option) == value) return;
        values.put(option, value);
        data.set("estado." + option.getKey(), value);
        save();
    }

    public boolean toggle(EventoOption option) {
        boolean newValue = !isEnabled(option);
        set(option, newValue);
        return newValue;
    }

    public void setAll(boolean value) {
        for (EventoOption option : EventoOption.values()) {
            if (!option.isRule()) continue;
            values.put(option, value);
            data.set("estado." + option.getKey(), value);
        }
        save();
    }

    
    public void resetAll() {
        for (EventoOption option : EventoOption.values()) {
            values.put(option, option.getDefaultValue());
            data.set("estado." + option.getKey(), option.getDefaultValue());
        }
        deathAction = DeathAction.ESPECTADOR;
        data.set("eliminacao.acao", deathAction.getKey());
        save();
    }

    

    public DeathAction getDeathAction() {
        return deathAction;
    }

    public void setDeathAction(DeathAction action) {
        deathAction = action;
        data.set("eliminacao.acao", action.getKey());
        save();
    }

    
    public DeathAction cycleDeathAction() {
        setDeathAction(deathAction.next());
        return deathAction;
    }

    

    
    public Location getSpawn() {
        return readLocation("spawn");
    }

    public void setSpawn(Location location) {
        data.set("spawn", location);
        save();
    }

    
    public Location getEliminatedSpawn() {
        return readLocation("eliminados");
    }

    public void setEliminatedSpawn(Location location) {
        data.set("eliminados", location);
        save();
    }

    

    
    public boolean isAnnounceWarned() {
        return data.getBoolean("anuncio.avisado", false);
    }

    public void setAnnounceWarned() {
        data.set("anuncio.avisado", true);
        save();
    }

    public boolean isAnnounceMvWarned() {
        return data.getBoolean("anuncio.avisado-multiverse", false);
    }

    public void setAnnounceMvWarned() {
        data.set("anuncio.avisado-multiverse", true);
        save();
    }

    

    
    public boolean isFlag(String key) {
        return data.getBoolean("extras." + key, false);
    }

    public void setFlag(String key, boolean value) {
        data.set("extras." + key, value);
        save();
    }

    public int getReviveCount(UUID uuid) {
        return data.getInt("revive-contagem." + uuid, 0);
    }

    public void incrementReviveCount(UUID uuid) {
        String key = "revive-contagem." + uuid;
        data.set(key, data.getInt(key, 0) + 1);
        save();
    }

    
    public Set<UUID> tempWhitelist() {
        Set<UUID> set = new HashSet<>();
        for (String id : data.getStringList("whitelist-temp")) {
            try {
                set.add(UUID.fromString(id));
            } catch (IllegalArgumentException ignored) {
                
            }
        }
        return set;
    }

    




    public boolean isSaidaEvento(UUID id) {
        return data.getStringList("saida-evento").contains(id.toString());
    }

    public void marcarSaidaEvento(UUID id) {
        Set<UUID> set = saidaEvento();
        if (set.add(id)) saveSaida(set);
    }

    public void limparSaidaEvento(UUID id) {
        Set<UUID> set = saidaEvento();
        if (set.remove(id)) saveSaida(set);
    }

    private Set<UUID> saidaEvento() {
        Set<UUID> set = new HashSet<>();
        for (String id : data.getStringList("saida-evento")) {
            try {
                set.add(UUID.fromString(id));
            } catch (IllegalArgumentException ignored) {
                
            }
        }
        return set;
    }

    private void saveSaida(Set<UUID> set) {
        List<String> ids = new ArrayList<>();
        for (UUID id : set) ids.add(id.toString());
        data.set("saida-evento", ids);
        save();
    }

    private void saveTemp(Set<UUID> set) {
        List<String> ids = new ArrayList<>();
        for (UUID id : set) ids.add(id.toString());
        data.set("whitelist-temp", ids);
        save();
    }

    public void addTempWhitelist(UUID id) {
        Set<UUID> set = tempWhitelist();
        if (set.add(id)) saveTemp(set);
    }

    public void removeTempWhitelist(UUID id) {
        Set<UUID> set = tempWhitelist();
        if (set.remove(id)) saveTemp(set);
    }

    public void clearTempWhitelist() {
        saveTemp(new HashSet<>());
    }

    private Location readLocation(String path) {
        Location location = data.getLocation(path);
        return (location != null && location.getWorld() != null) ? location : null;
    }

    private void save() {
        try {
            plugin.getDataFolder().mkdirs();
            data.save(file);
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, "Não foi possível salvar o data.yml", e);
        }
    }
}
