package com.exemplo.peventos.gui.submenu;

import com.exemplo.peventos.PEventos;
import com.exemplo.peventos.gui.BaseMenu;
import com.exemplo.peventos.manager.KitManager;
import com.exemplo.peventos.model.Kit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

import java.util.List;

public final class KitsMenu extends BaseMenu {

    private static final int BACK = 49;
    private static final int CREATE = 45;

    public KitsMenu(PEventos plugin) {
        super(plugin, "kits", 54);
    }

    @Override
    public void build() {
        inventory.clear();
        List<Kit> kits = plugin.kits().all();
        for (int i = 0; i < kits.size() && i < KitManager.MAX_KITS; i++) {
            Kit kit = kits.get(i);
            inventory.setItem(i, icon(kit.icon(), "kits.kit",
                    "kit", kit.name(), "itens", String.valueOf(KitManager.countItems(kit))));
        }
        inventory.setItem(CREATE, icon("kits.criar",
                "quantidade", String.valueOf(plugin.kits().count()),
                "max", String.valueOf(KitManager.MAX_KITS)));
        inventory.setItem(BACK, icon("voltar"));
        bottomBar();
    }

    @Override
    public void handleClick(Player player, int slot, ClickType click, ItemStack cursor) {
        if (slot == BACK) {
            back(player);
            return;
        }
        if (slot == CREATE) {
            if (!allowed(player, "eventos.kits")) return;
            player.closeInventory();
            plugin.kits().create(player, null);
            plugin.refreshMenus();
            return;
        }
        List<Kit> kits = plugin.kits().all();
        if (slot < 0 || slot >= kits.size() || slot >= KitManager.MAX_KITS) return;
        if (!allowed(player, "eventos.kits")) return;
        Kit kit = kits.get(slot);

        if (click == ClickType.RIGHT) {
            plugin.kits().give(player, kit);
            plugin.messages().send(player, "kit-entregue-jogador", "kit", kit.name());
        } else {
            int count = plugin.kits().giveToAll(kit);
            plugin.messages().send(player, "kit-entregue", "kit", kit.name(), "quantidade", String.valueOf(count));
        }
    }
}
