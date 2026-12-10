package com.exemplo.peventos.gui.submenu;

import com.exemplo.peventos.PEventos;
import com.exemplo.peventos.gui.BaseMenu;
import com.exemplo.peventos.manager.ArenaManager;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;


public final class ArenaMenu extends BaseMenu {

    
    private static final int BLOCK = 11;
    private static final int WIDTH = 12;
    private static final int HEIGHT = 13;
    private static final int CEILING = 14;
    private static final int FLOOR = 15;
    private static final int CEILING_BARRIER = 16;
    private static final int CREATE = 30;
    private static final int REMOVE = 32;
    private static final int BACK = 40;

    public ArenaMenu(PEventos plugin) {
        super(plugin, "arena", 45);
    }

    @Override
    public void build() {
        inventory.clear();
        ArenaManager arena = plugin.arena();
        var menus = plugin.menus();
        String block = arena.getBlock().name().toLowerCase();
        String width = String.valueOf(arena.getWidth());
        String height = String.valueOf(arena.getHeight());

        Material blockIcon = arena.getBlock().isItem() ? arena.getBlock() : Material.STONE;
        inventory.setItem(BLOCK, icon(blockIcon, "arena.bloco", "bloco", block));
        inventory.setItem(WIDTH, icon("arena.largura", "valor", width));
        inventory.setItem(HEIGHT, icon("arena.altura", "valor", height));
        inventory.setItem(CEILING, icon("arena.teto", "estado", stateText(arena.isCeiling())));
        inventory.setItem(FLOOR, icon("arena.chao", "estado", stateText(arena.isFloor())));
        inventory.setItem(CEILING_BARRIER, icon("arena.teto-barreira", "estado", stateText(arena.isCeilingBarrier())));
        inventory.setItem(CREATE, icon("arena.criar", "bloco", block, "largura", width, "altura", height));
        inventory.setItem(REMOVE, icon("arena.remover", "estado",
                menus.text(arena.exists() ? "arena-existe" : "arena-nao-existe")));
        inventory.setItem(BACK, icon("voltar"));
        frame();
    }

    @Override
    public void handleClick(Player player, int slot, ClickType click, ItemStack cursor) {
        ArenaManager arena = plugin.arena();
        int step = click.isShiftClick() ? 10 : 1;
        int delta = click.isRightClick() ? -step : step;
        switch (slot) {
            case BACK -> back(player);
            case BLOCK -> {
                if (!allowed(player, "eventos.arena")) return;
                ItemStack hand = player.getInventory().getItemInMainHand();
                if (hand == null || hand.getType().isAir() || !arena.setBlock(hand.getType())) {
                    plugin.messages().send(player, "arena-sem-bloco-na-mao");
                    return;
                }
                plugin.messages().send(player, "arena-bloco-definido", "bloco", arena.getBlock().name().toLowerCase());
                plugin.refreshMenus();
            }
            case WIDTH -> {
                if (!allowed(player, "eventos.arena")) return;
                arena.setWidth(arena.getWidth() + delta);
                plugin.refreshMenus();
            }
            case HEIGHT -> {
                if (!allowed(player, "eventos.arena")) return;
                arena.setHeight(arena.getHeight() + delta);
                plugin.refreshMenus();
            }
            case CEILING -> {
                if (!allowed(player, "eventos.arena")) return;
                arena.toggleCeiling();
                plugin.refreshMenus();
            }
            case FLOOR -> {
                if (!allowed(player, "eventos.arena")) return;
                arena.toggleFloor();
                plugin.refreshMenus();
            }
            case CEILING_BARRIER -> {
                if (!allowed(player, "eventos.arena")) return;
                arena.toggleCeilingBarrier();
                plugin.refreshMenus();
            }
            case CREATE -> {
                if (!allowed(player, "eventos.arena")) return;
                player.closeInventory();
                arena.create(player);
            }
            case REMOVE -> {
                if (!allowed(player, "eventos.arena")) return;
                player.closeInventory();
                arena.remove(player);
            }
            default -> { }
        }
    }
}
