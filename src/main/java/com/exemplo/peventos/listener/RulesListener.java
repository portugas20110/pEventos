package com.exemplo.peventos.listener;

import com.exemplo.peventos.PEventos;
import com.exemplo.peventos.model.EventoOption;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.EntityRegainHealthEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.weather.WeatherChangeEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;





public final class RulesListener implements Listener {

    private static final String BYPASS = "eventos.bypass";
    private static final long MESSAGE_GAP_MS = 2000L;

    private final PEventos plugin;
    private final Map<UUID, Long> lastMessage = new HashMap<>();

    public RulesListener(PEventos plugin) {
        this.plugin = plugin;
    }

    private boolean on(EventoOption option) {
        return plugin.state().isEnabled(option);
    }

    
    private boolean inEvent(Player player) {
        return plugin.entrada().isEventWorld(player.getWorld());
    }

    private boolean inEvent(World world) {
        return plugin.entrada().isEventWorld(world);
    }

    
    private void warn(Player player, String key) {
        long now = System.currentTimeMillis();
        Long last = lastMessage.get(player.getUniqueId());
        if (last != null && now - last < MESSAGE_GAP_MS) return;
        lastMessage.put(player.getUniqueId(), now);
        plugin.messages().send(player, key);
    }

    

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamageByEntity(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player victim)) return;
        if (!inEvent(victim)) return;
        Player attacker = attackerOf(event.getDamager());
        if (attacker == null) {
            if (isMobDamage(event.getDamager()) && !on(EventoOption.MOBS)) {
                event.setCancelled(true);
                warn(victim, "mobs-desativados");
            }
            return;
        }
        if (attacker.equals(victim)) return;

        if (plugin.modo().isParticipant(attacker) && plugin.modo().isParticipant(victim)) {
            return;
        }

        if (plugin.teams().sameTeam(attacker, victim)) {
            event.setCancelled(true);
            warn(attacker, "fogo-amigo");
            return;
        }
        if (!on(EventoOption.PVP)) {
            event.setCancelled(true);
            warn(attacker, "pvp-desativado");
        }
    }

    private Player attackerOf(Entity damager) {
        if (damager instanceof Player player) return player;
        if (damager instanceof Projectile projectile && projectile.getShooter() instanceof Player player) return player;
        return null;
    }

    private boolean isMobDamage(Entity damager) {
        if (damager instanceof Player) return false;
        if (damager instanceof LivingEntity) return true;
        return damager instanceof Projectile projectile && projectile.getShooter() instanceof LivingEntity;
    }

    @EventHandler(ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (!inEvent(player)) return;

        EntityDamageEvent.DamageCause cause = event.getCause();
        if (cause == EntityDamageEvent.DamageCause.FALL && !on(EventoOption.QUEDA)) {
            event.setCancelled(true);
            return;
        }
        if (isFire(cause) && !on(EventoOption.FOGO)) {
            event.setCancelled(true);
            warn(player, "fogo-desativado");
            return;
        }
        if (cause == EntityDamageEvent.DamageCause.DROWNING && !on(EventoOption.AFOGAMENTO)) {
            event.setCancelled(true);
            warn(player, "afogamento-desativado");
            return;
        }
        if (isExplosion(cause) && !on(EventoOption.EXPLOSAO)) {
            event.setCancelled(true);
            warn(player, "explosao-desativada");
        }
    }

    private boolean isFire(EntityDamageEvent.DamageCause cause) {
        return cause == EntityDamageEvent.DamageCause.FIRE
                || cause == EntityDamageEvent.DamageCause.FIRE_TICK
                || cause == EntityDamageEvent.DamageCause.LAVA
                || cause == EntityDamageEvent.DamageCause.HOT_FLOOR
                || cause.name().equals("CAMPFIRE");
    }

    private boolean isExplosion(EntityDamageEvent.DamageCause cause) {
        return cause == EntityDamageEvent.DamageCause.BLOCK_EXPLOSION
                || cause == EntityDamageEvent.DamageCause.ENTITY_EXPLOSION;
    }

    @EventHandler(ignoreCancelled = true)
    public void onRegain(EntityRegainHealthEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (!inEvent(player)) return;
        if (on(EventoOption.REGEN)) return;
        EntityRegainHealthEvent.RegainReason reason = event.getRegainReason();
        if (reason == EntityRegainHealthEvent.RegainReason.REGEN
                || reason == EntityRegainHealthEvent.RegainReason.SATIATED) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent event) {
        if (on(EventoOption.EXPLOSAO)) return;
        if (!inEvent(event.getBlock().getWorld())) return;
        event.blockList().clear();
    }

    @EventHandler(ignoreCancelled = true)
    public void onEntityExplode(EntityExplodeEvent event) {
        if (on(EventoOption.EXPLOSAO)) return;
        if (!inEvent(event.getLocation().getWorld())) return;
        event.blockList().clear();
    }

    @EventHandler(ignoreCancelled = true)
    public void onWeather(WeatherChangeEvent event) {
        if (on(EventoOption.CLIMA)) return;
        if (!event.toWeatherState()) return;
        if (!inEvent(event.getWorld())) return;
        event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onCreatureSpawn(CreatureSpawnEvent event) {
        if (on(EventoOption.SPAWN_MOBS)) return;
        if (!inEvent(event.getLocation().getWorld())) return;
        CreatureSpawnEvent.SpawnReason reason = event.getSpawnReason();
        if (reason == CreatureSpawnEvent.SpawnReason.NATURAL
                || reason == CreatureSpawnEvent.SpawnReason.CHUNK_GEN
                || reason == CreatureSpawnEvent.SpawnReason.SPAWNER
                || reason == CreatureSpawnEvent.SpawnReason.SILVERFISH_BLOCK
                || reason == CreatureSpawnEvent.SpawnReason.PATROL
                || reason == CreatureSpawnEvent.SpawnReason.NETHER_PORTAL) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onFood(FoodLevelChangeEvent event) {
        if (on(EventoOption.FOME)) return;
        if (event.getEntity() instanceof Player player
                && inEvent(player)
                && event.getFoodLevel() < player.getFoodLevel()) {
            event.setCancelled(true);
        }
    }

    

    @EventHandler(ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        if (!inEvent(player)) return;
        if (on(EventoOption.QUEBRAR) || player.hasPermission(BYPASS)) return;
        event.setCancelled(true);
        warn(player, "quebrar-desativado");
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        Player player = event.getPlayer();
        if (!inEvent(player)) return;
        if (on(EventoOption.COLOCAR) || player.hasPermission(BYPASS)) return;
        event.setCancelled(true);
        warn(player, "colocar-desativado");
    }

    @EventHandler(ignoreCancelled = true)
    public void onBucketEmpty(PlayerBucketEmptyEvent event) {
        Player player = event.getPlayer();
        if (!inEvent(player)) return;
        if (on(EventoOption.COLOCAR) || player.hasPermission(BYPASS)) return;
        event.setCancelled(true);
        warn(player, "colocar-desativado");
    }

    @EventHandler(ignoreCancelled = true)
    public void onBucketFill(PlayerBucketFillEvent event) {
        Player player = event.getPlayer();
        if (!inEvent(player)) return;
        if (on(EventoOption.QUEBRAR) || player.hasPermission(BYPASS)) return;
        event.setCancelled(true);
        warn(player, "quebrar-desativado");
    }

    

    @EventHandler(ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        if (!inEvent(player)) return;
        if (on(EventoOption.INTERACAO) || player.hasPermission(BYPASS)) return;
        if (event.getHand() != EquipmentSlot.HAND) return;
        event.setCancelled(true);
        warn(player, "interacao-desativada");
    }

    @EventHandler(ignoreCancelled = true)
    public void onInteractEntity(PlayerInteractEntityEvent event) {
        Player player = event.getPlayer();
        if (!inEvent(player)) return;
        if (on(EventoOption.INTERACAO) || player.hasPermission(BYPASS)) return;
        event.setCancelled(true);
        warn(player, "interacao-desativada");
    }

    @EventHandler(ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent event) {
        Player player = event.getPlayer();
        if (!inEvent(player)) return;
        if (on(EventoOption.DROPAR) || player.hasPermission(BYPASS)) return;
        event.setCancelled(true);
        warn(player, "dropar-desativado");
    }

    @EventHandler(ignoreCancelled = true)
    public void onChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        if (on(EventoOption.CHAT) || player.hasPermission(BYPASS)) return;
        if (!inEvent(player)) return;
        event.setCancelled(true);
        warn(player, "chat-desativado");
    }

    @EventHandler(ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        if (on(EventoOption.MOVIMENTO)) return;
        Player player = event.getPlayer();
        Location from = event.getFrom();
        Location to = event.getTo();
        if (to == null) return;
        
        if (from.getX() == to.getX() && from.getZ() == to.getZ()) return;
        if (!inEvent(player)) return;
        if (player.hasPermission(BYPASS)) return;
        Location fixed = from.clone();
        fixed.setYaw(to.getYaw());
        fixed.setPitch(to.getPitch());
        event.setTo(fixed);
        warn(player, "movimento-desativado");
    }
}