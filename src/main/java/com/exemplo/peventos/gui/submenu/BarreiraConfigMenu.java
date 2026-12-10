package com.exemplo.peventos.gui.submenu;

import com.exemplo.peventos.PEventos;
import com.exemplo.peventos.gui.BaseMenu;
import com.exemplo.peventos.manager.BarreiraManager;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

import java.util.List;

public final class BarreiraConfigMenu extends BaseMenu {

    private static final int INITIAL = 11;
    private static final int AMOUNT = 13;
    private static final int INTERVAL = 15;
    private static final int MIN = 20;
    private static final int SMOOTH = 22;
    private static final int BACK = 40;

    public BarreiraConfigMenu(PEventos plugin) {
        super(plugin, "barreira-config", 45);
    }

    @Override
    public void build() {
        inventory.clear();
        BarreiraManager b = plugin.barreira();
        inventory.setItem(INITIAL, icon("barreira.inicial", "valor", BarreiraManager.num(b.getInitial())));
        inventory.setItem(AMOUNT, icon("barreira.quantidade", "valor", String.valueOf(b.getAmount())));
        inventory.setItem(INTERVAL, icon("barreira.intervalo", "valor", BarreiraManager.format(b.getInterval())));
        inventory.setItem(MIN, icon("barreira.minimo", "valor", BarreiraManager.num(b.getMin())));
        inventory.setItem(SMOOTH, icon("barreira.suave", "estado", stateText(b.isSmooth())));
        inventory.setItem(BACK, icon("voltar"));
        frame();
    }

    @Override
    public void handleClick(Player player, int slot, ClickType click, ItemStack cursor) {
        if (slot == BACK) {
            new BarreiraMenu(plugin).open(player);
            return;
        }
        if (!allowed(player, "eventos.barreira")) return;
        BarreiraManager b = plugin.barreira();
        int sign = click.isRightClick() ? -1 : 1;
        boolean shift = click.isShiftClick();
        switch (slot) {
            case INITIAL -> b.setInitial(b.getInitial() + sign * (shift ? 100 : 10));
            case AMOUNT -> b.setAmount(b.getAmount() + sign * (shift ? 10 : 1));
            case INTERVAL -> b.setInterval(nextInterval(b.getInterval(), sign));
            case MIN -> b.setMin(b.getMin() + sign * (shift ? 100 : 10));
            case SMOOTH -> b.toggleSmooth();
            default -> { }
        }
        plugin.refreshMenus();
    }

    private long nextInterval(long current, int direction) {
        List<Integer> presets = plugin.barreira().presets();
        if (presets.isEmpty()) return current;
        if (direction > 0) {
            for (int preset : presets) if (preset > current) return preset;
            return presets.get(0);
        }
        for (int i = presets.size() - 1; i >= 0; i--) {
            if (presets.get(i) < current) return presets.get(i);
        }
        return presets.get(presets.size() - 1);
    }
}
