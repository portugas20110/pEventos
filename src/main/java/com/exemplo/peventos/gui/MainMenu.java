package com.exemplo.peventos.gui;

import com.exemplo.peventos.PEventos;
import com.exemplo.peventos.gui.submenu.ArenaMenu;
import com.exemplo.peventos.gui.submenu.BarreiraMenu;
import com.exemplo.peventos.gui.submenu.CooldownMenu;
import com.exemplo.peventos.gui.submenu.KitsMenu;
import com.exemplo.peventos.gui.submenu.PlayersMenu;
import com.exemplo.peventos.gui.submenu.ModosMenu;
import com.exemplo.peventos.gui.submenu.RulesMenu;
import com.exemplo.peventos.gui.submenu.UtilidadesMenu;
import com.exemplo.peventos.gui.submenu.TeamsMenu;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;












public final class MainMenu extends BaseMenu {

    private static final int STATUS = 4;
    private static final int RULES = 11;
    private static final int TEAMS = 13;
    private static final int COOLDOWN = 15;
    private static final int PLAYERS = 20;
    private static final int ARENA = 22;
    private static final int BORDER = 24;
    private static final int KITS = 29;
    private static final int ENTRY = 31;
    private static final int ANNOUNCE = 33;
    private static final int MODES = 38;
    private static final int UTILS = 40;
    private static final int RESET = 49;

    public MainMenu(PEventos plugin) {
        super(plugin, "principal", 54);
    }

    @Override
    public void build() {
        inventory.clear();
        var menus = plugin.menus();
        boolean open = plugin.entrada().isOpen();
        String entrada = menus.text(open ? "entrada-aberta" : "entrada-fechada");
        String times = menus.text(plugin.teams().isActive() ? "times-ativos" : "times-inativos");
        String cooldown = menus.text(plugin.cooldown().isActive() ? "cooldown-ativo" : "cooldown-inativo");
        String barreira = menus.text(plugin.barreira().isAuto() ? "barreira-auto-ligada" : "barreira-auto-desligada");
        String vivos = String.valueOf(plugin.players().aliveContestants().size());
        String eliminados = String.valueOf(plugin.players().eliminatedNames().size());

        if (viewer() != null) {
            inventory.setItem(STATUS, head(viewer(), "principal.status",
                    "jogador", viewer().getName(), "vivos", vivos, "eliminados", eliminados,
                    "times", times, "cooldown", cooldown, "entrada", entrada, "barreira", barreira));
        }

        inventory.setItem(RULES, icon("principal.regras"));
        inventory.setItem(TEAMS, icon("principal.times", "estado", times));
        inventory.setItem(COOLDOWN, icon("principal.cooldown", "estado", cooldown));
        inventory.setItem(PLAYERS, icon("principal.jogadores", "vivos", vivos, "eliminados", eliminados));
        inventory.setItem(ARENA, icon("principal.arena"));
        inventory.setItem(BORDER, icon("principal.barreira", "estado", barreira));
        inventory.setItem(KITS, icon("principal.kits", "quantidade", String.valueOf(plugin.kits().count())));
        inventory.setItem(ENTRY, icon("principal.entrada", "estado", entrada));

        inventory.setItem(ANNOUNCE, icon("principal.anunciar", "estado", ""));

        inventory.setItem(MODES, icon("principal.modos",
                "estado", plugin.menus().text(plugin.modo().isPilaresActive() ? "modo-ativo" : "modo-inativo"),
                "mundo", plugin.modo().pilaresWorldDisplay()));
        inventory.setItem(UTILS, icon("principal.utilidades"));
        inventory.setItem(RESET, icon("principal.resetar"));
        frame();
    }

    @Override
    public void handleClick(Player player, int slot, ClickType click, ItemStack cursor) {
        switch (slot) {
            case RULES -> {
                if (allowed(player, "eventos.regras")) new RulesMenu(plugin).open(player);
            }
            case TEAMS -> {
                if (allowed(player, "eventos.times")) new TeamsMenu(plugin).open(player);
            }
            case COOLDOWN -> {
                if (allowed(player, "eventos.cooldown")) new CooldownMenu(plugin).open(player);
            }
            case PLAYERS -> {
                if (allowed(player, "eventos.gerir")) new PlayersMenu(plugin).open(player);
            }
            case ARENA -> {
                if (allowed(player, "eventos.arena")) new ArenaMenu(plugin).open(player);
            }
            case BORDER -> {
                if (allowed(player, "eventos.barreira")) new BarreiraMenu(plugin).open(player);
            }
            case KITS -> {
                if (allowed(player, "eventos.kits")) new KitsMenu(plugin).open(player);
            }
            case MODES -> {
                if (allowed(player, "eventos.modos")) new ModosMenu(plugin).open(player);
            }
            case UTILS -> {
                if (allowed(player, "eventos.utilidades")) new UtilidadesMenu(plugin).open(player);
            }
            case ENTRY -> {
                if (!allowed(player, "eventos.entrada")) return;
                if (plugin.entrada().isOpen()) plugin.entrada().close(); else plugin.entrada().open();
                plugin.refreshMenus();
            }
            case ANNOUNCE -> {
                if (allowed(player, "eventos.anunciar")) plugin.anuncio().start(player);
            }
            case RESET -> {
                if (!allowed(player, "eventos.gerir")) return;
                if (!click.isShiftClick()) {
                    plugin.messages().send(player, "reset-confirmar");
                    return;
                }
                plugin.resetEvent();
            }
            default -> { }
        }
    }
}
