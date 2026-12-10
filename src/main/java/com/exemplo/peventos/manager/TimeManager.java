package com.exemplo.peventos.manager;

import com.exemplo.peventos.PEventos;
import com.exemplo.peventos.model.EventoTeam;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;







public final class TimeManager {

    private final PEventos plugin;
    private final NamespacedKey armorKey;
    private final Map<UUID, EventoTeam> assignment = new HashMap<>();
    private final Map<UUID, ItemStack[]> savedArmor = new HashMap<>();
    private final Map<UUID, ItemStack[]> kitArmor = new HashMap<>();
    private final Map<EventoTeam, Team> scoreboardTeams = new EnumMap<>(EventoTeam.class);
    private boolean active;

    public TimeManager(PEventos plugin) {
        this.plugin = plugin;
        this.armorKey = new NamespacedKey(plugin, "armadura_time");
    }

    
    public static boolean isStaff(Player player) {
        return player.isOp() || player.hasPermission(AcessoManager.PANEL_PERMISSION);
    }

    
    private boolean eligible(Player player) {
        return !isStaff(player)
                && plugin.entrada().isEventWorld(player.getWorld())
                && player.getGameMode() != GameMode.SPECTATOR
                && !plugin.players().isEliminated(player.getUniqueId());
    }

    public boolean isActive() {
        return active;
    }

    public EventoTeam getTeam(Player player) {
        return assignment.get(player.getUniqueId());
    }

    public boolean sameTeam(Player a, Player b) {
        if (!active) return false;
        EventoTeam first = getTeam(a);
        return first != null && first == getTeam(b);
    }

    public int getCount(EventoTeam team) {
        int count = 0;
        for (EventoTeam value : assignment.values()) {
            if (value == team) count++;
        }
        return count;
    }

    
    public String teamName(EventoTeam team) {
        return plugin.messages().msg("nome-time-" + team.getKey());
    }

    public String nickname(Player player, EventoTeam team) {
        return plugin.messages().msg("nick-time-" + team.getKey(), "jogador", player.getName());
    }

    public void applyIdentity(Player player) {
        EventoTeam team = assignment.get(player.getUniqueId());
        if (!active || team == null || !plugin.entrada().isEventWorld(player.getWorld())) {
            resetIdentity(player);
            if (active && team != null) removeFromScoreboard(player);
            return;
        }
        applyTab(player, team);
        if (!isTabEnabled()) {
            applyTeam(player, team);
        }
    }

    private void applyTeam(Player player, EventoTeam team) {
        if (Bukkit.getScoreboardManager() != null) {
            applyTeamToScoreboard(Bukkit.getScoreboardManager().getMainScoreboard(), player, team);
        }
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            Scoreboard board = viewer.getScoreboard();
            if (board != null) applyTeamToScoreboard(board, player, team);
        }
    }

    private void applyTeamToScoreboard(Scoreboard board, Player player, EventoTeam team) {
        String teamName = "pev_" + team.getKey();
        Team sbTeam = board.getTeam(teamName);
        if (sbTeam == null) {
            try {
                sbTeam = board.registerNewTeam(teamName);
            } catch (IllegalArgumentException ignored) {
                sbTeam = board.getTeam(teamName);
            }
        }
        if (sbTeam == null) return;
        sbTeam.setAllowFriendlyFire(false);
        sbTeam.setPrefix("");
        sbTeam.setSuffix("");
        sbTeam.setColor(team.getChatColor());
        sbTeam.setOption(Team.Option.NAME_TAG_VISIBILITY, Team.OptionStatus.ALWAYS);
        Team current = board.getEntryTeam(player.getName());
        if (current != null && !current.getName().equals(teamName)) {
            try {
                current.removeEntry(player.getName());
            } catch (IllegalStateException ignored) {
            }
        }
        try {
            sbTeam.addEntry(player.getName());
        } catch (IllegalStateException ignored) {
        }
        scoreboardTeams.put(team, sbTeam);
    }

    private boolean isTabEnabled() {
        return Bukkit.getPluginManager().isPluginEnabled("TAB");
    }

    private void applyTab(Player player, EventoTeam team) {
        if (!isTabEnabled()) return;
        try {
            Class<?> apiCl = Class.forName("me.neznamy.tab.api.TabAPI");
            Object api = apiCl.getMethod("getInstance").invoke(null);
            if (api == null) return;
            Object ntm = apiCl.getMethod("getNameTagManager").invoke(api);
            if (ntm == null) return;
            Object tabPlayer = apiCl.getMethod("getPlayer", UUID.class).invoke(api, player.getUniqueId());
            if (tabPlayer == null) return;
            Class<?> tabPlayerCl = Class.forName("me.neznamy.tab.api.TabPlayer");

            String base = getLuckPermsPrefix(player);
            if (base.isEmpty()) {
                base = getTabString(tabPlayerCl, tabPlayer, "getOriginalPrefix");
                if (base.isEmpty()) base = getTabString(tabPlayerCl, tabPlayer, "getCustomPrefix");
                if (base.isEmpty()) base = getTabString(tabPlayerCl, tabPlayer, "getPrefix");
            }

            String color = "\u00A7" + team.getChatColor().getChar();
            String cleanBase = stripTrailingTeamColor(base);
            String prefix = cleanBase + color;
            ntm.getClass().getMethod("setPrefix", tabPlayerCl, String.class).invoke(ntm, tabPlayer, prefix);
        } catch (Throwable ignored) {
        }
    }

    private String getLuckPermsPrefix(Player player) {
        try {
            Class<?> provider = Class.forName("net.luckperms.api.LuckPermsProvider");
            Object lp = provider.getMethod("get").invoke(null);
            Object userManager = lp.getClass().getMethod("getUserManager").invoke(lp);
            Object user = userManager.getClass().getMethod("getUser", UUID.class).invoke(userManager, player.getUniqueId());
            if (user == null) return "";
            Object cached = user.getClass().getMethod("getCachedData").invoke(user);
            Object meta = cached.getClass().getMethod("getMetaData").invoke(cached);
            Object prefix = meta.getClass().getMethod("getPrefix").invoke(meta);
            return prefix instanceof String s ? s : "";
        } catch (Throwable ignored) {
            return "";
        }
    }

    private String getTabString(Class<?> tabPlayerCl, Object tabPlayer, String method) {
        try {
            Object value = tabPlayerCl.getMethod(method).invoke(tabPlayer);
            if (value instanceof String s) return s;
        } catch (Throwable ignored) {
        }
        return "";
    }

    private String stripTrailingTeamColor(String input) {
        if (input == null || input.isEmpty()) return "";
        String out = input;
        String blue = "\u00A7" + EventoTeam.AZUL.getChatColor().getChar();
        String red = "\u00A7" + EventoTeam.VERMELHO.getChatColor().getChar();
        while (out.endsWith(blue) || out.endsWith(red)) {
            out = out.substring(0, out.length() - 2);
        }
        return out;
    }

    private void resetTab(Player player) {
        if (!Bukkit.getPluginManager().isPluginEnabled("TAB")) return;
        try {
            Class<?> apiCl = Class.forName("me.neznamy.tab.api.TabAPI");
            Object api = apiCl.getMethod("getInstance").invoke(null);
            if (api == null) return;
            Object ntm = apiCl.getMethod("getNameTagManager").invoke(api);
            if (ntm == null) return;
            Object tabPlayer = apiCl.getMethod("getPlayer", UUID.class).invoke(api, player.getUniqueId());
            if (tabPlayer == null) return;
            Class<?> tabPlayerCl = Class.forName("me.neznamy.tab.api.TabPlayer");
            try {
                ntm.getClass().getMethod("setPrefix", tabPlayerCl, String.class).invoke(ntm, tabPlayer, (String) null);
            } catch (Throwable ignored) {
                ntm.getClass().getMethod("resetPrefix", tabPlayerCl).invoke(ntm, tabPlayer);
            }
        } catch (Throwable ignored) {
        }
    }

    public void resetIdentity(Player player) {
        player.setDisplayName(player.getName());
        player.setPlayerListName(player.getName());
        resetTab(player);
    }

    public void refreshIdentities() {
        for (UUID uuid : assignment.keySet()) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) applyIdentity(player);
        }
    }

    public void applyKitArmor(Player player, ItemStack[] armor) {
        EventoTeam team = assignment.get(player.getUniqueId());
        if (!active || team == null || armor == null) return;
        if (!plugin.entrada().isEventWorld(player.getWorld())) return;
        for (ItemStack item : armor) {
            if (item == null || !item.hasItemMeta()) continue;
            ItemMeta meta = item.getItemMeta();
            if (meta instanceof LeatherArmorMeta leather) {
                leather.setColor(team.getArmorColor());
                item.setItemMeta(leather);
            }
        }
    }

    

    public void activate(CommandSender sender) {
        if (active) {
            plugin.messages().send(sender, "times-ja-ativos");
            return;
        }
        List<Player> list = new ArrayList<>();
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (eligible(player)) list.add(player);
        }
        int min = plugin.getConfig().getInt("times.minimo-jogadores");
        if (list.size() < min) {
            plugin.messages().send(sender, "times-poucos-jogadores", "minimo", String.valueOf(min));
            return;
        }
        active = true;
        registerScoreboardTeams();
        Collections.shuffle(list);
        for (int i = 0; i < list.size(); i++) {
            assign(list.get(i), i % 2 == 0 ? EventoTeam.AZUL : EventoTeam.VERMELHO);
        }
        announce();
    }

    public void reshuffle(CommandSender sender) {
        if (!active) {
            plugin.messages().send(sender, "times-nao-ativos");
            return;
        }
        List<Player> list = new ArrayList<>();
        for (UUID uuid : new ArrayList<>(assignment.keySet())) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null && plugin.entrada().isEventWorld(player.getWorld())) list.add(player);
        }
        Collections.shuffle(list);
        for (int i = 0; i < list.size(); i++) {
            assign(list.get(i), i % 2 == 0 ? EventoTeam.AZUL : EventoTeam.VERMELHO);
        }
        announce();
    }

    public void deactivate(CommandSender sender) {
        if (!active) {
            plugin.messages().send(sender, "times-nao-ativos");
            return;
        }
        deactivateQuiet();
        plugin.messages().broadcast("times-desativados");
    }

    
    public void deactivateQuiet() {
        if (!active) return;
        for (UUID uuid : new ArrayList<>(assignment.keySet())) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) {
                stripTagged(player);
                resetIdentity(player);
                removeFromScoreboard(player);
            }
        }
        assignment.clear();
        savedArmor.clear();
        kitArmor.clear();
        for (Team team : scoreboardTeams.values()) {
            try {
                team.unregister();
            } catch (IllegalStateException ignored) {
                
            }
        }
        scoreboardTeams.clear();
        active = false;
        plugin.visibilidade().refreshNicks();
    }

    private void announce() {
        plugin.visibilidade().refreshNicks();
        refreshIdentities();
        plugin.messages().broadcast("times-ativados",
                "azul", String.valueOf(getCount(EventoTeam.AZUL)),
                "vermelho", String.valueOf(getCount(EventoTeam.VERMELHO)));
    }

    

    
    public void handleJoin(Player player) {
        if (!active) {
            stripTagged(player);
            resetIdentity(player);
            return;
        }
        if (!plugin.entrada().isEventWorld(player.getWorld())) {
            restoreOutside(player);
            return;
        }
        if (assignment.containsKey(player.getUniqueId())) {
            reapplyArmor(player);
            plugin.visibilidade().refreshNicks();
            applyIdentity(player);
            return;
        }
        if (!eligible(player)) {
            stripTagged(player);
            resetIdentity(player);
            return;
        }
        EventoTeam team = getCount(EventoTeam.AZUL) <= getCount(EventoTeam.VERMELHO)
                ? EventoTeam.AZUL : EventoTeam.VERMELHO;
        assign(player, team);
        plugin.visibilidade().refreshNicks();
        applyIdentity(player);
    }

    public void handleQuit(Player player) {
        if (assignment.containsKey(player.getUniqueId())) {
            stripTagged(player);
            resetIdentity(player);
            removeFromScoreboard(player);
        }
    }

    
    public void reapplyArmor(Player player) {
        EventoTeam team = assignment.get(player.getUniqueId());
        if (!active || team == null) return;
        if (!plugin.entrada().isEventWorld(player.getWorld())) {
            restoreOutside(player);
            return;
        }
        applyIdentity(player);
    }

    private void restoreOutside(Player player) {
        stripTagged(player);
        resetIdentity(player);
        removeFromScoreboard(player);
    }

    
    public void removeTaggedDrops(List<ItemStack> drops) {
        drops.removeIf(this::isTagged);
    }

    

    private void assign(Player player, EventoTeam team) {
        UUID uuid = player.getUniqueId();
        removeFromScoreboard(player);
        assignment.put(uuid, team);
        applyIdentity(player);
        Team sbTeam = scoreboardTeams.get(team);
        if (sbTeam != null) sbTeam.addEntry(player.getName());
        plugin.messages().send(player, "voce-no-time", "time", teamName(team));
    }

    private void restore(Player player) {
        UUID uuid = player.getUniqueId();
        stripTagged(player);
        resetIdentity(player);
        kitArmor.remove(uuid);
        ItemStack[] original = savedArmor.remove(uuid);
        if (original != null) player.getInventory().setArmorContents(original);
        removeFromScoreboard(player);
        assignment.remove(uuid);
    }

    private void giveArmor(Player player, EventoTeam team) {
        ItemStack[] armor = {
                piece(Material.LEATHER_BOOTS, team),
                piece(Material.LEATHER_LEGGINGS, team),
                piece(Material.LEATHER_CHESTPLATE, team),
                piece(Material.LEATHER_HELMET, team)
        };
        player.getInventory().setArmorContents(armor);
    }

    private ItemStack piece(Material material, EventoTeam team) {
        ItemStack item = new ItemStack(material);
        ItemMeta base = item.getItemMeta();
        if (base instanceof LeatherArmorMeta meta) {
            meta.setColor(team.getArmorColor());
            meta.setDisplayName(teamName(team));
            meta.setUnbreakable(true);
            meta.getPersistentDataContainer().set(armorKey, PersistentDataType.BYTE, (byte) 1);
            item.setItemMeta(meta);
        }
        return item;
    }

    public boolean isTeamArmor(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;
        ItemMeta meta = item.getItemMeta();
        return meta != null && meta.getPersistentDataContainer().has(armorKey, PersistentDataType.BYTE);
    }

    private boolean isTagged(ItemStack item) {
        return isTeamArmor(item);
    }

    
    private void stripTagged(Player player) {
        PlayerInventory inv = player.getInventory();
        ItemStack[] armor = inv.getArmorContents();
        boolean changed = false;
        for (int i = 0; i < armor.length; i++) {
            if (isTagged(armor[i])) {
                armor[i] = null;
                changed = true;
            }
        }
        if (changed) inv.setArmorContents(armor);
        ItemStack[] storage = inv.getStorageContents();
        boolean storageChanged = false;
        for (int i = 0; i < storage.length; i++) {
            if (isTagged(storage[i])) {
                storage[i] = null;
                storageChanged = true;
            }
        }
        if (storageChanged) inv.setStorageContents(storage);
    }

    private void registerScoreboardTeams() {
        if (Bukkit.getScoreboardManager() == null) return;
        registerScoreboardTeams(Bukkit.getScoreboardManager().getMainScoreboard());
    }

    private void registerScoreboardTeams(Scoreboard board) {
        for (EventoTeam team : EventoTeam.values()) {
            String name = "pev_" + team.getKey();
            Team sbTeam = board.getTeam(name);
            if (sbTeam == null) sbTeam = board.registerNewTeam(name);
            sbTeam.setAllowFriendlyFire(false);
            sbTeam.setPrefix("");
            sbTeam.setSuffix("");
            sbTeam.setColor(team.getChatColor());
            sbTeam.setOption(Team.Option.NAME_TAG_VISIBILITY, Team.OptionStatus.ALWAYS);
            scoreboardTeams.put(team, sbTeam);
        }
    }

    private void removeFromScoreboard(Player player) {
        if (Bukkit.getScoreboardManager() != null) {
            Scoreboard main = Bukkit.getScoreboardManager().getMainScoreboard();
            for (EventoTeam team : EventoTeam.values()) {
                Team sbTeam = main.getTeam("pev_" + team.getKey());
                if (sbTeam != null) sbTeam.removeEntry(player.getName());
            }
        }
        Scoreboard own = player.getScoreboard();
        if (own != null) {
            for (EventoTeam team : EventoTeam.values()) {
                Team sbTeam = own.getTeam("pev_" + team.getKey());
                if (sbTeam != null) sbTeam.removeEntry(player.getName());
            }
        }
        for (Team team : scoreboardTeams.values()) {
            try {
                team.removeEntry(player.getName());
            } catch (IllegalStateException ignored) {
            }
        }
    }
}