package com.exemplo.peventos.gui.submenu;

import com.exemplo.peventos.PEventos;
import com.exemplo.peventos.gui.BaseMenu;
import com.exemplo.peventos.model.EventoOption;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

import java.util.List;

public final class RulesMenu extends BaseMenu {

    private static final int INFO = 4;
    private static final int[] SLOTS = {11, 12, 13, 14, 15, 20, 21, 22, 23, 24, 29, 30};
    private static final int ENABLE_ALL = 48;
    private static final int BACK = 49;
    private static final int DISABLE_ALL = 50;

    private static final List<EventoOption> RULES = List.of(
            EventoOption.PVP, EventoOption.MOBS, EventoOption.FOGO, EventoOption.QUEDA,
            EventoOption.FOME, EventoOption.REGEN, EventoOption.QUEBRAR, EventoOption.COLOCAR,
            EventoOption.INTERACAO, EventoOption.CHAT, EventoOption.MOVIMENTO, EventoOption.ELIMINACAO
    );

    public RulesMenu(PEventos plugin) {
        super(plugin, "regras", 54);
    }

    @Override
    public void build() {
        inventory.clear();
        int ativos = 0;
        for (EventoOption r : RULES) if (plugin.state().isEnabled(r)) ativos++;
        inventory.setItem(INFO, icon("regras.info",
                "ativos", String.valueOf(ativos),
                "total", String.valueOf(RULES.size())));

        for (int i = 0; i < RULES.size() && i < SLOTS.length; i++) {
            optionIcon(SLOTS[i], RULES.get(i));
        }

        inventory.setItem(ENABLE_ALL, icon("regras.ativar-todas"));
        inventory.setItem(BACK, icon("voltar"));
        inventory.setItem(DISABLE_ALL, icon("regras.desativar-todas"));
        frame();
    }

    @Override
    public void handleClick(Player player, int slot, ClickType click, ItemStack cursor) {
        if (slot == BACK) {
            back(player);
            return;
        }
        if (slot == ENABLE_ALL) {
            if (click.isShiftClick()) bulk(player, true);
            else plugin.messages().send(player, "regras-confirmar-ativar");
            return;
        }
        if (slot == DISABLE_ALL) {
            if (click.isShiftClick()) bulk(player, false);
            else plugin.messages().send(player, "regras-confirmar-desativar");
            return;
        }
        for (int i = 0; i < SLOTS.length; i++) {
            if (slot == SLOTS[i]) {
                toggleOption(player, RULES.get(i), "eventos.regras");
                return;
            }
        }
    }

    private void bulk(Player player, boolean enable) {
        if (!allowed(player, "eventos.regras")) return;
        for (EventoOption r : RULES) plugin.state().set(r, enable);
        plugin.messages().broadcastEventWorld(enable ? "regras-todas-ativadas" : "regras-todas-desativadas",
                "jogador", player.getName());
        plugin.refreshMenus();
    }

    private int enabledCount() {
        int c = 0;
        for (EventoOption r : RULES) if (plugin.state().isEnabled(r)) c++;
        return c;
    }
}
