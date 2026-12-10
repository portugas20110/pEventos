package com.exemplo.peventos.gui;

import com.exemplo.peventos.PEventos;
import com.exemplo.peventos.model.EventoOption;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.List;







public abstract class BaseMenu implements InventoryHolder {

    protected final PEventos plugin;
    protected final Inventory inventory;
    private Player viewer;

    protected BaseMenu(PEventos plugin, String titleKey, int size) {
        this.plugin = plugin;
        this.inventory = Bukkit.createInventory(this, size, plugin.menus().title(titleKey));
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    
    public abstract void build();

    
    public abstract void handleClick(Player player, int slot, ClickType click, ItemStack cursor);

    public final void open(Player player) {
        this.viewer = player;
        build();
        player.openInventory(inventory);
        plugin.registerMenu(inventory, this);
    }

    protected Player viewer() {
        return viewer;
    }

    
    public void closeForViewer() {
        if (viewer != null && viewer.isOnline()) {
            viewer.closeInventory();
        }
    }

    

    
    protected ItemStack icon(String path, String... pairs) {
        return icon(plugin.menus().material(path), path, pairs);
    }

    protected ItemStack icon(Material material, String path, String... pairs) {
        return build(material, plugin.menus().name(path, pairs), plugin.menus().lore(path, pairs));
    }

    protected ItemStack build(Material material, String name, List<String> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            if (lore != null && !lore.isEmpty()) meta.setLore(lore);
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS);
            item.setItemMeta(meta);
        }
        return item;
    }

    
    protected void fillBackground() {
        ItemStack pane = build(plugin.menus().decoration("fundo"), " ", null);
        for (int i = 0; i < inventory.getSize(); i++) {
            if (inventory.getItem(i) == null) inventory.setItem(i, pane);
        }
    }

    



    protected void frame() {
        int rows = inventory.getSize() / 9;
        ItemStack border = build(plugin.menus().decoration("borda"), " ", null);
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            int row = slot / 9;
            int col = slot % 9;
            boolean edge = row == 0 || row == rows - 1 || col == 0 || col == 8;
            if (edge && inventory.getItem(slot) == null) inventory.setItem(slot, border);
        }
        fillBackground();
    }

    
    protected void bottomBar() {
        ItemStack border = build(plugin.menus().decoration("borda"), " ", null);
        for (int slot = inventory.getSize() - 9; slot < inventory.getSize(); slot++) {
            if (inventory.getItem(slot) == null) inventory.setItem(slot, border);
        }
        fillBackground();
    }

    
    protected ItemStack head(OfflinePlayer owner, String path, String... pairs) {
        ItemStack item = icon(Material.PLAYER_HEAD, path, pairs);
        if (item.getItemMeta() instanceof SkullMeta skull) {
            skull.setOwningPlayer(owner);
            item.setItemMeta(skull);
        }
        return item;
    }

    protected String stateText(boolean enabled) {
        return plugin.menus().text(enabled ? "ativado" : "desativado");
    }

    
    protected void optionIcon(int slot, EventoOption option) {
        String estado = stateText(plugin.state().isEnabled(option));
        String shortPath = "opcoes." + option.getKey();
        String name = plugin.menus().text("estado-nome",
                "opcao", plugin.menus().name(shortPath), "estado", estado);
        List<String> lore = new ArrayList<>(plugin.menus().lore(shortPath));
        lore.add("");
        lore.add(plugin.menus().text("estado-linha", "estado", estado));
        lore.add(plugin.menus().text("dica-alternar"));
        inventory.setItem(slot, build(plugin.menus().material(shortPath), name, lore));
    }

    
    protected void optionState(int slot, EventoOption option) {
        boolean on = plugin.state().isEnabled(option);
        Material glass = plugin.menus().decoration(on ? "ativado" : "desativado");
        inventory.setItem(slot, build(glass, stateText(on), null));
    }

    

    protected boolean allowed(Player player, String permission) {
        if (player.hasPermission(permission)) return true;
        plugin.messages().send(player, "sem-permissao");
        return false;
    }

    
    protected void toggleOption(Player player, EventoOption option, String permission) {
        if (!allowed(player, permission)) return;
        boolean now = plugin.state().toggle(option);
        plugin.messages().broadcastEventWorld("opcao-alterada",
                "opcao", plugin.menus().name("opcoes." + option.getKey()),
                "estado", stateText(now),
                "jogador", player.getName());
        plugin.refreshMenus();
    }

    protected void back(Player player) {
        new MainMenu(plugin).open(player);
    }
}
