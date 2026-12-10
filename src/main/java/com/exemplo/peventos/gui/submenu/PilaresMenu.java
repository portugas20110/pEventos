package com.exemplo.peventos.gui.submenu;

import com.exemplo.peventos.PEventos;
import com.exemplo.peventos.gui.BaseMenu;
import com.exemplo.peventos.manager.ModoManager;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

public final class PilaresMenu extends BaseMenu {

    private static final int WORLD = 10;
    private static final int HEIGHT = 12;
    private static final int SPACING = 14;
    private static final int INTERVAL = 16;
    private static final int DEATH = 22;
    private static final int START = 29;
    private static final int STOP = 31;
    private static final int INFO = 33;
    private static final int BACK = 40;

    public PilaresMenu(PEventos plugin) {
        super(plugin, "pilares", 45);
    }

    @Override
    public void build() {
        inventory.clear();
        var menus = plugin.menus();
        ModoManager modo = plugin.modo();
        String estado = menus.text(modo.isPilaresActive() ? "modo-ativo" : "modo-inativo");
        String mundo = modo.pilaresWorldDisplay();
        String altura = String.valueOf(modo.getPilaresHeight());
        String espacamento = String.valueOf(modo.getPilaresSpacing());
        String intervalo = String.valueOf(modo.getPilaresInterval());
        int jogadores = modo.isPilaresActive() ? modo.activePlayerCount() : modo.candidates().size();
        int staff = modo.isPilaresActive() ? modo.activeStaffCount() : modo.staffCandidates().size();
        String barreira = plugin.barreira().currentSizeText() == null
                ? menus.text("barreira-sem") : plugin.barreira().currentSizeText();

        inventory.setItem(WORLD, icon("pilares.mundo", "mundo", mundo));
        inventory.setItem(HEIGHT, icon("pilares.altura", "valor", altura));
        inventory.setItem(SPACING, icon("pilares.espacamento", "valor", espacamento));
        inventory.setItem(INTERVAL, icon("pilares.intervalo", "valor", intervalo));
        inventory.setItem(DEATH, icon("pilares.morte", "valor", modo.deathActionLabel()));
        inventory.setItem(START, icon("pilares.iniciar",
                "mundo", mundo,
                "jogadores", String.valueOf(jogadores),
                "staff", String.valueOf(staff),
                "altura", altura,
                "intervalo", intervalo,
                "estado", estado));
        inventory.setItem(STOP, icon("pilares.parar", "estado", estado));
        inventory.setItem(INFO, icon("pilares.info",
                "estado", estado,
                "mundo", mundo,
                "jogadores", String.valueOf(jogadores),
                "staff", String.valueOf(staff),
                "eliminados", String.valueOf(modo.activeEliminatedCount()),
                "barreira", barreira));
        inventory.setItem(BACK, icon("voltar"));
        frame();
    }

    @Override
    public void handleClick(Player player, int slot, ClickType click, ItemStack cursor) {
        if (slot == BACK) {
            new ModosMenu(plugin).open(player);
            return;
        }
        if (!allowed(player, "eventos.modos")) return;
        ModoManager modo = plugin.modo();
        int sign = click.isRightClick() ? -1 : 1;
        boolean shift = click.isShiftClick();
        switch (slot) {
            case WORLD -> new ModoMundoMenu(plugin).open(player);
            case HEIGHT -> modo.setPilaresHeight(modo.getPilaresHeight() + sign * (shift ? 5 : 1));
            case SPACING -> modo.setPilaresSpacing(modo.getPilaresSpacing() + sign * (shift ? 2 : 1));
            case INTERVAL -> modo.setPilaresInterval(modo.getPilaresInterval() + sign * (shift ? 5 : 1));
            case DEATH -> {
                modo.cycleDeathAction();
                plugin.messages().send(player, "modo-morte-alterada", "acao", modo.deathActionLabel());
            }
            case START -> {
                if (modo.isPilaresActive()) {
                    plugin.messages().send(player, "modo-pilares-ja-ativo");
                    return;
                }
                modo.startPillars(player);
            }
            case STOP -> {
                if (!modo.isPilaresActive()) {
                    plugin.messages().send(player, "modo-pilares-nao-ativo");
                    return;
                }
                if (!shift) {
                    plugin.messages().send(player, "modo-parar-confirmar");
                    return;
                }
                modo.stopPillars(player);
            }
            default -> { }
        }
        plugin.refreshMenus();
    }
}
