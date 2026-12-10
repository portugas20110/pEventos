package com.exemplo.peventos.manager;

import com.exemplo.peventos.PEventos;
import com.exemplo.peventos.model.Kit;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.io.File;
import java.io.IOException;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Level;

public final class KitManager {

    public static final int MAX_KITS = 45;

    private final PEventos plugin;
    private final File file;
    private final Map<String, Kit> kits = new LinkedHashMap<>();

    public KitManager(PEventos plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "kits.yml");
        load();
    }

    public List<Kit> all() {
        return new ArrayList<>(kits.values());
    }

    public int count() {
        return kits.size();
    }

    public List<String> ids() {
        return new ArrayList<>(kits.keySet());
    }

    public Kit find(String input) {
        return kits.get(slug(input));
    }

    public static int countItems(Kit kit) {
        int count = 0;
        if (kit.items() != null) {
            for (ItemStack item : kit.items()) {
                if (item != null && !item.getType().isAir()) count++;
            }
        }
        if (kit.armor() != null) {
            for (ItemStack item : kit.armor()) {
                if (item != null && !item.getType().isAir()) count++;
            }
        }
        if (kit.offhand() != null && !kit.offhand().getType().isAir()) count++;
        return count;
    }

    private String autoName() {
        for (int n = 1; n <= MAX_KITS + 1; n++) {
            String candidate = "Kit " + n;
            if (!kits.containsKey(slug(candidate))) return candidate;
        }
        return "Kit " + System.currentTimeMillis();
    }

    public void create(Player player, String forcedName) {
        String name = forcedName;
        if (name == null || name.isBlank()) name = autoName();
        name = name.trim();
        String id = slug(name);
        if (id.isEmpty()) {
            plugin.messages().send(player, "kit-nome-invalido");
            return;
        }
        boolean existed = kits.containsKey(id);
        if (!existed && kits.size() >= MAX_KITS) {
            plugin.messages().send(player, "kit-cheio", "max", String.valueOf(MAX_KITS));
            return;
        }
        Kit snapshot = capture(player, id, name);
        if (countItems(snapshot) == 0) {
            plugin.messages().send(player, "kit-vazio");
            return;
        }
        kits.put(id, snapshot);
        save();
        plugin.messages().send(player, existed ? "kit-atualizado" : "kit-criado", "kit", name);
    }

    public void updateFromPlayer(Player player, String id) {
        Kit old = kits.get(slug(id));
        if (old == null) {
            plugin.messages().send(player, "kit-nao-existe", "kit", id);
            return;
        }
        Kit snapshot = capture(player, old.id(), old.name());
        if (countItems(snapshot) == 0) {
            plugin.messages().send(player, "kit-vazio");
            return;
        }
        kits.put(old.id(), snapshot);
        save();
        plugin.messages().send(player, "kit-editado", "kit", old.name());
    }

    private Kit capture(Player player, String id, String name) {
        PlayerInventory inv = player.getInventory();
        ItemStack[] stored = inv.getStorageContents();
        ItemStack[] items = new ItemStack[stored.length];
        for (int i = 0; i < stored.length; i++) {
            if (stored[i] != null && !stored[i].getType().isAir()) items[i] = stored[i].clone();
        }
        ItemStack[] rawArmor = inv.getArmorContents();
        ItemStack[] armor = new ItemStack[rawArmor.length];
        for (int i = 0; i < rawArmor.length; i++) {
            if (rawArmor[i] != null && !rawArmor[i].getType().isAir()) armor[i] = rawArmor[i].clone();
        }
        ItemStack rawOff = inv.getItemInOffHand();
        ItemStack offhand = rawOff != null && !rawOff.getType().isAir() ? rawOff.clone() : null;

        Material icon = Material.CHEST;
        for (ItemStack item : items) {
            if (item != null && !item.getType().isAir()) {
                icon = item.getType();
                break;
            }
        }
        if (icon == Material.CHEST) {
            for (ItemStack item : armor) {
                if (item != null && !item.getType().isAir()) {
                    icon = item.getType();
                    break;
                }
            }
        }
        if (icon == Material.CHEST && offhand != null) icon = offhand.getType();
        return new Kit(id, name, icon, items, armor, offhand);
    }

    public void rename(CommandSender sender, String id, String newName) {
        Kit old = kits.get(slug(id));
        if (old == null) {
            plugin.messages().send(sender, "kit-nao-existe", "kit", id);
            return;
        }
        String newId = slug(newName);
        if (newId.isEmpty() || (!newId.equals(old.id()) && kits.containsKey(newId))) {
            plugin.messages().send(sender, "kit-nome-invalido");
            return;
        }
        Map<String, Kit> rebuilt = new LinkedHashMap<>();
        for (Map.Entry<String, Kit> entry : kits.entrySet()) {
            if (entry.getKey().equals(old.id())) {
                rebuilt.put(newId, new Kit(newId, newName.trim(), old.icon(),
                        old.items(), old.armor(), old.offhand()));
            } else {
                rebuilt.put(entry.getKey(), entry.getValue());
            }
        }
        kits.clear();
        kits.putAll(rebuilt);
        save();
        plugin.messages().send(sender, "kit-renomeado", "kit", old.name(), "novo", newName.trim());
    }

    public void delete(CommandSender sender, String id) {
        Kit kit = kits.remove(slug(id));
        if (kit == null) {
            plugin.messages().send(sender, "kit-nao-existe", "kit", id);
            return;
        }
        save();
        plugin.messages().send(sender, "kit-apagado", "kit", kit.name());
    }

    public void give(Player player, Kit kit) {
        PlayerInventory inv = player.getInventory();
        ItemStack[] items = new ItemStack[inv.getStorageContents().length];
        if (kit.items() != null) {
            for (int i = 0; i < items.length && i < kit.items().length; i++) {
                if (kit.items()[i] != null && !kit.items()[i].getType().isAir()) items[i] = kit.items()[i].clone();
            }
        }
        inv.setStorageContents(items);
        ItemStack[] armor = new ItemStack[inv.getArmorContents().length];
        if (kit.armor() != null) {
            for (int i = 0; i < armor.length && i < kit.armor().length; i++) {
                if (kit.armor()[i] != null && !kit.armor()[i].getType().isAir()) armor[i] = kit.armor()[i].clone();
            }
        }
        plugin.teams().applyKitArmor(player, armor);
        inv.setArmorContents(armor);
        plugin.teams().applyIdentity(player);
        ItemStack off = kit.offhand();
        inv.setItemInOffHand(off == null || off.getType().isAir() ? null : off.clone());
    }

    public int giveToAll(Kit kit) {
        List<Player> list = plugin.players().alive();
        for (Player player : list) give(player, kit);
        return list.size();
    }

    public static String slug(String input) {
        if (input == null) return "";
        String text = Normalizer.normalize(org.bukkit.ChatColor.stripColor(input), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "_")
                .replaceAll("^_+|_+$", "");
        return text;
    }

    private void load() {
        kits.clear();
        if (!file.exists()) return;
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection root = yaml.getConfigurationSection("kits");
        if (root == null) return;
        for (String id : root.getKeys(false)) {
            ConfigurationSection section = root.getConfigurationSection(id);
            if (section == null) continue;
            String name = section.getString("nome");
            Material icon = Material.matchMaterial(String.valueOf(section.getString("icone")));
            if (icon == null) icon = Material.CHEST;

            ItemStack[] items = new ItemStack[36];
            ConfigurationSection itemSection = section.getConfigurationSection("itens");
            if (itemSection != null) {
                for (String key : itemSection.getKeys(false)) {
                    try {
                        int slot = Integer.parseInt(key);
                        if (slot >= 0 && slot < items.length) items[slot] = itemSection.getItemStack(key);
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
            ItemStack[] armor = new ItemStack[4];
            ConfigurationSection armorSection = section.getConfigurationSection("armadura");
            if (armorSection != null) {
                for (String key : armorSection.getKeys(false)) {
                    try {
                        int slot = Integer.parseInt(key);
                        if (slot >= 0 && slot < armor.length) armor[slot] = armorSection.getItemStack(key);
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
            ItemStack offhand = section.getItemStack("mao");
            kits.put(id, new Kit(id, name == null ? id : name, icon, items, armor, offhand));
        }
    }

    private void save() {
        YamlConfiguration yaml = new YamlConfiguration();
        for (Kit kit : kits.values()) {
            String base = "kits." + kit.id();
            yaml.set(base + ".nome", kit.name());
            yaml.set(base + ".icone", kit.icon().name());
            if (kit.items() != null) {
                for (int i = 0; i < kit.items().length; i++) {
                    if (kit.items()[i] != null) yaml.set(base + ".itens." + i, kit.items()[i]);
                }
            }
            if (kit.armor() != null) {
                for (int i = 0; i < kit.armor().length; i++) {
                    if (kit.armor()[i] != null) yaml.set(base + ".armadura." + i, kit.armor()[i]);
                }
            }
            if (kit.offhand() != null) yaml.set(base + ".mao", kit.offhand());
        }
        try {
            plugin.getDataFolder().mkdirs();
            yaml.save(file);
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, "Não foi possível salvar o kits.yml", e);
        }
    }
}
