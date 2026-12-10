package com.exemplo.peventos.manager;

import com.exemplo.peventos.PEventos;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;






public final class LimpezaManager {

    private final PEventos plugin;
    private final NamespacedKey tag;

    public LimpezaManager(PEventos plugin) {
        this.plugin = plugin;
        this.tag = new NamespacedKey(plugin, "entidade_evento");
    }

    
    public void track(Entity entity) {
        entity.getPersistentDataContainer().set(tag, PersistentDataType.BYTE, (byte) 1);
    }

    public boolean isTracked(Entity entity) {
        return entity.getPersistentDataContainer().has(tag, PersistentDataType.BYTE);
    }

    
    public int cleanTracked() {
        int count = 0;
        for (Entity entity : all()) {
            if (isTracked(entity) && !isProtected(entity)) {
                entity.remove();
                count++;
            }
        }
        return count;
    }

    
    public int cleanAllMobs() {
        boolean skipNamed = plugin.getConfig().getBoolean("limpeza.ignorar-nomeados");
        int count = 0;
        for (Entity entity : all()) {
            if (!(entity instanceof LivingEntity) || entity instanceof Player || entity instanceof ArmorStand) continue;
            if (isProtected(entity)) continue;
            if (skipNamed && entity.getCustomName() != null) continue;
            entity.remove();
            count++;
        }
        return count;
    }

    
    public int cleanItems() {
        int count = 0;
        for (Entity entity : all()) {
            if (entity instanceof Item) {
                entity.remove();
                count++;
            }
        }
        return count;
    }

    
    private boolean isProtected(Entity entity) {
        return entity instanceof Player || entity.hasMetadata("NPC");
    }

    
    private List<Entity> all() {
        List<Entity> list = new ArrayList<>();
        World world = plugin.entrada().eventWorld();
        if (world != null) list.addAll(world.getEntities());
        return list;
    }
}
