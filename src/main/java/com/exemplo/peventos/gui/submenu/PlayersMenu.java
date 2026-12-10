package com.exemplo.peventos.gui.submenu;

import com.exemplo.peventos.PEventos;
import com.exemplo.peventos.gui.BaseMenu;
import com.exemplo.peventos.model.DeathAction;
import com.exemplo.peventos.model.EventoOption;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;


public final class PlayersMenu extends BaseMenu {

    
    private static final int HEAL = 11;
    private static final int TP_ALL = 12;
    private static final int SPAWN = 13;
    private static final int REVIVE = 14;
    private static final int ALIVE = 15;
    private static final int ELIMINATION = 20;
    private static final int DEATH_ACTION = 22;
    private static final int DEATH_SPOT = 24;
    private static final int ELIMINATION_STATE = 29;
    private static final int CLEAR = 33;
    private static final int BACK = 40;

    public PlayersMenu(PEventos plugin) {
        super(plugin, "jogadores", 45);
    }

    @Override
    public void build() {
        inventory.clear();
        var menus = plugin.menus();
        String vivos = String.valueOf(plugin.players().aliveContestants().size());
        String eliminados = String.valueOf(plugin.players().eliminatedNames().size());

        inventory.setItem(HEAL, icon("jogadores.curar"));
        inventory.setItem(TP_ALL, icon("jogadores.tpall"));
        inventory.setItem(SPAWN, icon("jogadores.spawn"));
        inventory.setItem(REVIVE, icon("jogadores.reviver"));
        inventory.setItem(ALIVE, icon("jogadores.vivos", "vivos", vivos, "eliminados", eliminados));
        inventory.setItem(CLEAR, icon("jogadores.limpar"));

        optionIcon(ELIMINATION, EventoOption.ELIMINACAO);
        optionState(ELIMINATION_STATE, EventoOption.ELIMINACAO);

        boolean spectator = plugin.state().getDeathAction() == DeathAction.ESPECTADOR;
        inventory.setItem(DEATH_ACTION, icon(spectator ? "jogadores.acao-espectador" : "jogadores.acao-kick"));
        boolean spotSet = plugin.state().getEliminatedSpawn() != null;
        inventory.setItem(DEATH_SPOT, icon("jogadores.local-espectador", "estado",
                menus.text(spotSet ? "definido" : "nao-definido")));

        inventory.setItem(BACK, icon("voltar"));
        frame();
    }

    @Override
    public void handleClick(Player player, int slot, ClickType click, ItemStack cursor) {
        switch (slot) {
            case BACK -> back(player);
            case HEAL -> {
                if (allowed(player, "eventos.gerir")) plugin.players().healAll(player);
            }
            case TP_ALL -> {
                if (allowed(player, "eventos.gerir")) plugin.players().teleportAllTo(player, player.getLocation());
            }
            case SPAWN -> {
                if (!allowed(player, "eventos.gerir")) return;
                new SpawnMenu(plugin).open(player);
            }
            case REVIVE -> {
                if (!allowed(player, "eventos.gerir")) return;
                if (click.isShiftClick()) {
                    plugin.players().reviveAll(true);
                    plugin.refreshMenus();
                } else {
                    new ReviveMenu(plugin, null, 0).open(player);
                }
            }
            case ALIVE -> {
                if (allowed(player, "eventos.gerir")) plugin.players().listAlive(player);
            }
            case CLEAR -> {
                if (!allowed(player, "eventos.gerir")) return;
                if (!click.isShiftClick()) {
                    plugin.messages().send(player, "limpar-confirmar");
                    return;
                }
                plugin.players().clearInventories(player);
            }
            case ELIMINATION, ELIMINATION_STATE -> toggleOption(player, EventoOption.ELIMINACAO, "eventos.gerir");
            case DEATH_ACTION -> {
                if (!allowed(player, "eventos.gerir")) return;
                DeathAction now = plugin.state().cycleDeathAction();
                plugin.messages().broadcast("morte-acao-alterada",
                        "acao", plugin.menus().text(now == DeathAction.KICK ? "acao-kick" : "acao-espectador"),
                        "jogador", player.getName());
                plugin.refreshMenus();
            }
            case DEATH_SPOT -> {
                if (!allowed(player, "eventos.gerir")) return;
                if (click.isRightClick()) {
                    plugin.state().setEliminatedSpawn(player.getLocation());
                    plugin.messages().send(player, "espectador-definido");
                    plugin.refreshMenus();
                } else {
                    Location spot = plugin.state().getEliminatedSpawn();
                    if (spot == null) {
                        plugin.messages().send(player, "espectador-nao-definido");
                    } else {
                        player.teleport(spot);
                        plugin.messages().send(player, "teleportado-espectador");
                    }
                }
            }
            default -> { }
        }
    }
}
