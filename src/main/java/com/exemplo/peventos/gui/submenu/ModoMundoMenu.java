package com.exemplo.peventos.gui.submenu;

import com.exemplo.peventos.PEventos;
import com.exemplo.peventos.gui.BaseMenu;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class ModoMundoMenu extends BaseMenu {

    private static final int PER_PAGE = 45;
    private static final int BACK = 45;
    private static final int PREV = 46;
    private static final int EVENT_WORLD = 49;
    private static final int NEXT = 52;

    private int page;

    public ModoMundoMenu(PEventos plugin) {
        super(plugin, "modo-mundos", 54);
    }

    private List<World> worlds() {
        List<World> list = new ArrayList<>(Bukkit.getWorlds());
        list.sort(Comparator.comparing(w -> w.getName().toLowerCase()));
        return list;
    }

    private int pages(int total) {
        return Math.max(1, (total + PER_PAGE - 1) / PER_PAGE);
    }

    @Override
    public void build() {
        inventory.clear();
        var menus = plugin.menus();
        List<World> list = worlds();
        int pages = pages(list.size());
        if (page >= pages) page = pages - 1;
        if (page < 0) page = 0;
        String selected = plugin.modo().pilaresWorldDisplay();

        for (int i = 0; i < PER_PAGE; i++) {
            int index = page * PER_PAGE + i;
            if (index >= list.size()) break;
            World world = list.get(index);
            boolean current = world.getName().equalsIgnoreCase(selected);
            inventory.setItem(i, icon(Material.GRASS_BLOCK, "modo-mundos.mundo",
                    "mundo", world.getName(),
                    "jogadores", String.valueOf(world.getPlayers().size()),
                    "ambiente", world.getEnvironment().name().toLowerCase(),
                    "estado", menus.text(current ? "definido" : "nao-definido")));
        }

        String p = String.valueOf(page + 1);
        String total = String.valueOf(pages);
        inventory.setItem(BACK, icon("voltar"));
        inventory.setItem(EVENT_WORLD, icon("modo-mundos.evento",
                "mundo", plugin.entrada().eventWorldName() == null
                        ? menus.text("modo-mundo-evento") : plugin.entrada().eventWorldName()));
        if (page > 0) inventory.setItem(PREV, icon("modo-mundos.anterior", "pagina", p, "paginas", total));
        if (page < pages - 1) inventory.setItem(NEXT, icon("modo-mundos.proximo", "pagina", p, "paginas", total));
        bottomBar();
    }

    @Override
    public void handleClick(Player player, int slot, ClickType click, ItemStack cursor) {
        if (slot == BACK) {
            new PilaresMenu(plugin).open(player);
            return;
        }
        if (!allowed(player, "eventos.modos")) return;
        if (slot == PREV) {
            if (page > 0) {
                page--;
                build();
            }
            return;
        }
        if (slot == NEXT) {
            page++;
            build();
            return;
        }
        if (slot == EVENT_WORLD) {
            plugin.modo().setPilaresWorld("");
            plugin.messages().send(player, "modo-mundo-selecionado",
                    "mundo", plugin.modo().pilaresWorldDisplay());
            new PilaresMenu(plugin).open(player);
            return;
        }
        List<World> list = worlds();
        int index = page * PER_PAGE + slot;
        if (slot < PER_PAGE && index < list.size()) {
            World world = list.get(index);
            plugin.modo().setPilaresWorld(world.getName());
            plugin.messages().send(player, "modo-mundo-selecionado", "mundo", world.getName());
            new PilaresMenu(plugin).open(player);
        }
    }
}
