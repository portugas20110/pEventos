package com.exemplo.peventos.gui.submenu;

import com.exemplo.peventos.PEventos;
import com.exemplo.peventos.gui.BaseMenu;
import com.exemplo.peventos.manager.CooldownManager;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;


public final class CooldownMenu extends BaseMenu {

    private static final int FIRST_PRESET = 11;   
    private static final int STOP = 22;
    private static final int MODO = 23;
    private static final int BACK = 31;

    public CooldownMenu(PEventos plugin) {
        super(plugin, "cooldown", 36);
    }

    private List<Integer> presets() {
        List<Integer> list = new ArrayList<>();
        for (int seconds : plugin.getConfig().getIntegerList("cooldown.presets")) {
            if (seconds > 0 && list.size() < 5) list.add(seconds);
        }
        return list;
    }

    @Override
    public void build() {
        inventory.clear();
        String estado = plugin.menus().text(plugin.cooldown().isActive() ? "cooldown-ativo" : "cooldown-inativo");
        List<Integer> presets = presets();
        for (int i = 0; i < presets.size(); i++) {
            inventory.setItem(FIRST_PRESET + i, icon("cooldown.preset",
                    "tempo", plugin.cooldown().format(presets.get(i)), "estado", estado));
        }
        inventory.setItem(STOP, icon("cooldown.parar", "estado", estado));
        inventory.setItem(MODO, icon("cooldown.modo",
                "modo", plugin.cooldown().getModo() == CooldownManager.Modo.TITULO
                        ? plugin.menus().text("cooldown-modo-titulo")
                        : plugin.menus().text("cooldown-modo-bossbar")));
        inventory.setItem(BACK, icon("voltar"));
        frame();
    }

    @Override
    public void handleClick(Player player, int slot, ClickType click, ItemStack cursor) {
        if (slot == BACK) {
            back(player);
            return;
        }
        if (slot == STOP) {
            if (!allowed(player, "eventos.cooldown")) return;
            plugin.cooldown().stop(player);
            plugin.refreshMenus();
            return;
        }
        if (slot == MODO) {
            if (!allowed(player, "eventos.cooldown")) return;
            CooldownManager.Modo novo = plugin.cooldown().getModo() == CooldownManager.Modo.BOSSBAR
                    ? CooldownManager.Modo.TITULO : CooldownManager.Modo.BOSSBAR;
            plugin.cooldown().setModo(novo);
            String modo = novo == CooldownManager.Modo.TITULO
                    ? plugin.menus().text("cooldown-modo-titulo")
                    : plugin.menus().text("cooldown-modo-bossbar");
            // Mensagem apenas para quem alterou o modo, sem nick.
            player.sendMessage(plugin.messages().format("{prefixo}&7Modo do cooldown alterado para {modo}",
                    "modo", modo));
            plugin.refreshMenus();
            return;
        }
        List<Integer> presets = presets();
        int index = slot - FIRST_PRESET;
        if (index >= 0 && index < presets.size()) {
            if (!allowed(player, "eventos.cooldown")) return;
            plugin.cooldown().start(player, presets.get(index));
            plugin.refreshMenus();
        }
    }
}
