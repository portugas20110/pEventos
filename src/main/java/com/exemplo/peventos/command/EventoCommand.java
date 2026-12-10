package com.exemplo.peventos.command;

import com.exemplo.peventos.PEventos;
import com.exemplo.peventos.gui.MainMenu;
import com.exemplo.peventos.gui.submenu.ArenaMenu;
import com.exemplo.peventos.gui.submenu.BarreiraMenu;
import com.exemplo.peventos.manager.BarreiraManager;
import com.exemplo.peventos.gui.submenu.KitsMenu;
import com.exemplo.peventos.gui.submenu.ModosMenu;
import com.exemplo.peventos.gui.submenu.PilaresMenu;
import com.exemplo.peventos.gui.submenu.ReviveMenu;
import com.exemplo.peventos.gui.submenu.UtilidadesMenu;
import com.exemplo.peventos.gui.submenu.WhitelistMenu;
import org.bukkit.OfflinePlayer;
import com.exemplo.peventos.manager.AcessoManager;
import com.exemplo.peventos.model.DeathAction;
import com.exemplo.peventos.model.Kit;
import com.exemplo.peventos.model.ModoDeathAction;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;


public final class EventoCommand implements CommandExecutor, TabCompleter {

    private static final List<String> SUBS = Arrays.asList(
            "menu", "times", "cooldown", "entrada", "spawn", "espectador", "morte", "kit", "arena",
            "acesso", "anunciar", "barreira", "modos", "utilidades", "esconder", "barra", "whitelist", "entidades", "entrar", "curar", "tpall", "limpar", "vivos", "revive", "resetar", "reload");

    private final PEventos plugin;

    public EventoCommand(PEventos plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0 || args[0].equalsIgnoreCase("menu")) {
            Player player = playerOnly(sender);
            if (player != null && has(sender, AcessoManager.PANEL_PERMISSION)) {
                new MainMenu(plugin).open(player);
            }
            return true;
        }
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "times" -> times(sender, args);
            case "cooldown" -> cooldown(sender, args);
            case "entrada" -> entrada(sender, args);
            case "spawn" -> spawn(sender, args);
            case "espectador" -> espectador(sender, args);
            case "morte" -> morte(sender, args);
            case "kit" -> kit(sender, args);
            case "arena" -> arena(sender, args);
            case "acesso" -> acesso(sender, args);
            case "anunciar" -> anunciar(sender, args);
            case "barreira" -> barreira(sender, args);
            case "modos" -> modos(sender, args);
            case "utilidades" -> {
                Player player = playerOnly(sender);
                if (player != null && has(sender, "eventos.utilidades")) new UtilidadesMenu(plugin).open(player);
            }
            case "esconder" -> esconder(sender, args);
            case "barra" -> barra(sender, args);
            case "whitelist" -> whitelist(sender, args);
            case "entidades" -> entidades(sender, args);

            case "entrar" -> entrar(sender);
            case "curar" -> {
                if (has(sender, "eventos.gerir")) plugin.players().healAll(sender);
            }
            case "tpall" -> {
                Player player = playerOnly(sender);
                if (player != null && has(sender, "eventos.gerir")) {
                    plugin.players().teleportAllTo(sender, player.getLocation());
                }
            }
            case "limpar" -> {
                if (has(sender, "eventos.gerir")) plugin.players().clearInventories(sender);
            }
            case "vivos" -> {
                if (has(sender, "eventos.gerir")) plugin.players().listAlive(sender);
            }
            case "revive" -> revive(sender, args);
            case "resetar" -> {
                if (has(sender, "eventos.gerir")) plugin.resetEvent();
            }
            case "reload" -> {
                if (has(sender, "eventos.reload")) {
                    plugin.reloadAll();
                    plugin.messages().send(sender, "recarregado");
                }
            }
            default -> plugin.messages().send(sender, "uso");
        }
        return true;
    }

    

    private boolean has(CommandSender sender, String permission) {
        if (sender.hasPermission(permission)) return true;
        plugin.messages().send(sender, "sem-permissao");
        return false;
    }

    private Player playerOnly(CommandSender sender) {
        if (sender instanceof Player player) return player;
        plugin.messages().send(sender, "apenas-jogadores");
        return null;
    }

    private String join(String[] args, int from) {
        return String.join(" ", Arrays.copyOfRange(args, from, args.length));
    }

    private void usage(CommandSender sender) {
        plugin.messages().send(sender, "uso");
    }

    

    private void times(CommandSender sender, String[] args) {
        if (!has(sender, "eventos.times")) return;
        if (args.length < 2) {
            usage(sender);
            return;
        }
        switch (args[1].toLowerCase(Locale.ROOT)) {
            case "ativar" -> plugin.teams().activate(sender);
            case "desativar" -> plugin.teams().deactivate(sender);
            case "sortear" -> plugin.teams().reshuffle(sender);
            default -> usage(sender);
        }
        plugin.refreshMenus();
    }

    private void cooldown(CommandSender sender, String[] args) {
        if (!has(sender, "eventos.cooldown")) return;
        if (args.length < 2) {
            usage(sender);
            return;
        }
        if (args[1].equalsIgnoreCase("parar")) {
            plugin.cooldown().stop(sender);
        } else {
            try {
                plugin.cooldown().start(sender, Integer.parseInt(args[1]));
            } catch (NumberFormatException e) {
                plugin.messages().send(sender, "cooldown-invalido",
                        "max", String.valueOf(plugin.getConfig().getInt("cooldown.max-segundos")));
            }
        }
        plugin.refreshMenus();
    }

    private void entrada(CommandSender sender, String[] args) {
        if (!has(sender, "eventos.entrada")) return;
        if (args.length < 2) {
            usage(sender);
            return;
        }
        switch (args[1].toLowerCase(Locale.ROOT)) {
            case "abrir" -> plugin.entrada().open();
            case "fechar" -> plugin.entrada().close();
            default -> usage(sender);
        }
        plugin.refreshMenus();
    }

    private void spawn(CommandSender sender, String[] args) {
        if (!has(sender, "eventos.gerir")) return;
        if (args.length < 2) {
            usage(sender);
            return;
        }
        switch (args[1].toLowerCase(Locale.ROOT)) {
            case "definir" -> {
                Player player = playerOnly(sender);
                if (player == null) return;
                plugin.state().setSpawn(player.getLocation());
                plugin.messages().send(sender, "spawn-definido");
            }
            case "ir" -> {
                Player player = playerOnly(sender);
                if (player == null) return;
                Location spawn = plugin.state().getSpawn();
                if (spawn == null) plugin.messages().send(sender, "spawn-nao-definido");
                else player.teleport(spawn);
            }
            case "todos" -> plugin.players().teleportAllToSpawn(sender);
            default -> usage(sender);
        }
    }

    private void espectador(CommandSender sender, String[] args) {
        if (!has(sender, "eventos.gerir")) return;
        Player player = playerOnly(sender);
        if (player == null) return;
        if (args.length < 2) {
            usage(sender);
            return;
        }
        switch (args[1].toLowerCase(Locale.ROOT)) {
            case "definir" -> {
                plugin.state().setEliminatedSpawn(player.getLocation());
                plugin.messages().send(sender, "espectador-definido");
            }
            case "ir" -> {
                Location spot = plugin.state().getEliminatedSpawn();
                if (spot == null) plugin.messages().send(sender, "espectador-nao-definido");
                else player.teleport(spot);
            }
            default -> usage(sender);
        }
    }

    private void morte(CommandSender sender, String[] args) {
        if (!has(sender, "eventos.gerir")) return;
        if (args.length < 2) {
            usage(sender);
            return;
        }
        DeathAction action = DeathAction.fromKey(args[1], null);
        if (action == null) {
            usage(sender);
            return;
        }
        plugin.state().setDeathAction(action);
        plugin.messages().broadcast("morte-acao-alterada",
                "acao", plugin.menus().text(action == DeathAction.KICK ? "acao-kick" : "acao-espectador"),
                "jogador", sender.getName());
        plugin.refreshMenus();
    }

    private void kit(CommandSender sender, String[] args) {
        if (!has(sender, "eventos.kits")) return;
        String sub = args.length < 2 ? "menu" : args[1].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "menu" -> {
                Player player = playerOnly(sender);
                if (player != null) new KitsMenu(plugin).open(player);
            }
            case "listar" -> {
                List<String> names = new ArrayList<>();
                for (Kit kit : plugin.kits().all()) names.add(kit.name());
                if (names.isEmpty()) plugin.messages().send(sender, "kit-lista-vazia");
                else plugin.messages().send(sender, "kit-lista",
                        "quantidade", String.valueOf(names.size()), "lista", String.join(", ", names));
            }
            case "criar" -> {
                Player player = playerOnly(sender);
                if (player == null) return;
                String name = args.length >= 3 ? join(args, 2) : null;
                plugin.kits().create(player, name);
                plugin.refreshMenus();
            }
            case "dar" -> kitGive(sender, args);
            case "editar" -> {
                Player player = playerOnly(sender);
                if (player == null || args.length < 3) {
                    if (player != null) usage(sender);
                    return;
                }
                plugin.kits().updateFromPlayer(player, join(args, 2));
                plugin.refreshMenus();
            }
            case "renomear" -> {
                if (args.length < 4) {
                    usage(sender);
                    return;
                }
                plugin.kits().rename(sender, args[2], join(args, 3));
                plugin.refreshMenus();
            }
            case "apagar" -> {
                if (args.length < 3) {
                    usage(sender);
                    return;
                }
                plugin.kits().delete(sender, join(args, 2));
                plugin.refreshMenus();
            }
            default -> usage(sender);
        }
    }

    private void kitGive(CommandSender sender, String[] args) {
        if (args.length < 3) {
            usage(sender);
            return;
        }
        Kit kit = plugin.kits().find(args[2]);
        if (kit == null) {
            plugin.messages().send(sender, "kit-nao-existe", "kit", args[2]);
            return;
        }
        if (args.length >= 4 && args[3].equalsIgnoreCase("todos")) {
            int count = plugin.kits().giveToAll(kit);
            plugin.messages().send(sender, "kit-entregue", "kit", kit.name(), "quantidade", String.valueOf(count));
            return;
        }
        Player target = args.length >= 4 ? Bukkit.getPlayerExact(args[3])
                : (sender instanceof Player p ? p : null);
        if (target == null) {
            plugin.messages().send(sender, "jogador-nao-encontrado", "jogador", args.length >= 4 ? args[3] : "-");
            return;
        }
        plugin.kits().give(target, kit);
        plugin.messages().send(target, "kit-entregue-jogador", "kit", kit.name());
        if (!target.equals(sender)) {
            plugin.messages().send(sender, "kit-entregue", "kit", kit.name(), "quantidade", "1");
        }
    }

    private void arena(CommandSender sender, String[] args) {
        if (!has(sender, "eventos.arena")) return;
        String sub = args.length < 2 ? "menu" : args[1].toLowerCase(Locale.ROOT);
        var arena = plugin.arena();
        switch (sub) {
            case "menu" -> {
                Player player = playerOnly(sender);
                if (player != null) new ArenaMenu(plugin).open(player);
            }
            case "bloco" -> {
                Material material = null;
                if (args.length >= 3) {
                    material = Material.matchMaterial(args[2]);
                } else if (sender instanceof Player p) {
                    material = p.getInventory().getItemInMainHand().getType();
                    if (material.isAir()) {
                        plugin.messages().send(sender, "arena-sem-bloco-na-mao");
                        return;
                    }
                }
                if (material == null || !arena.setBlock(material)) {
                    plugin.messages().send(sender, "arena-bloco-invalido");
                    return;
                }
                plugin.messages().send(sender, "arena-bloco-definido", "bloco", arena.getBlock().name().toLowerCase(Locale.ROOT));
            }
            case "tamanho" -> {
                if (args.length < 4) {
                    usage(sender);
                    return;
                }
                try {
                    arena.setWidth(Integer.parseInt(args[2]));
                    arena.setHeight(Integer.parseInt(args[3]));
                } catch (NumberFormatException e) {
                    usage(sender);
                    return;
                }
                plugin.messages().send(sender, "arena-tamanho",
                        "largura", String.valueOf(arena.getWidth()), "altura", String.valueOf(arena.getHeight()));
            }
            case "teto" -> {
                boolean now = arena.toggleCeiling();
                plugin.messages().send(sender, "arena-teto", "estado", plugin.menus().text(now ? "ativado" : "desativado"));
            }
            case "chao" -> {
                boolean now = arena.toggleFloor();
                plugin.messages().send(sender, "arena-chao", "estado", plugin.menus().text(now ? "ativado" : "desativado"));
            }
            case "teto-barreira" -> {
                boolean now = arena.toggleCeilingBarrier();
                plugin.messages().send(sender, "arena-teto-barreira", "estado", plugin.menus().text(now ? "ativado" : "desativado"));
            }
            case "criar" -> {
                Player player = playerOnly(sender);
                if (player != null) arena.create(player);
            }
            case "remover" -> arena.remove(sender);
            case "info" -> plugin.messages().send(sender, "arena-info",
                    "bloco", arena.getBlock().name().toLowerCase(Locale.ROOT),
                    "largura", String.valueOf(arena.getWidth()),
                    "altura", String.valueOf(arena.getHeight()),
                    "teto", plugin.menus().text(arena.isCeiling() ? "ativado" : "desativado"),
                    "chao", plugin.menus().text(arena.isFloor() ? "ativado" : "desativado"),
                    "existe", plugin.menus().text(arena.exists() ? "arena-existe" : "arena-nao-existe"));
            default -> usage(sender);
        }
        plugin.refreshMenus();
    }

    private void acesso(CommandSender sender, String[] args) {
        if (!has(sender, "eventos.acesso")) return;
        if (args.length >= 4 && args[1].equalsIgnoreCase("grupo")) {
            boolean give = args[2].equalsIgnoreCase("dar");
            if (!give && !args[2].equalsIgnoreCase("remover")) {
                usage(sender);
                return;
            }
            plugin.acesso().change(sender, args[3], true, give);
            return;
        }
        if (args.length >= 3) {
            boolean give = args[1].equalsIgnoreCase("dar");
            if (!give && !args[1].equalsIgnoreCase("remover")) {
                usage(sender);
                return;
            }
            plugin.acesso().change(sender, args[2], false, give);
            return;
        }
        usage(sender);
    }

    private void anunciar(CommandSender sender, String[] args) {
        if (!has(sender, "eventos.anunciar")) return;
        Player player = playerOnly(sender);
        if (player == null) return;

        
        if (args.length < 2) {
            plugin.anuncio().start(player, null);
            return;
        }
        String color = plugin.anuncio().resolveColor(args[1]);
        if (color != null) {
            if (args.length >= 3) plugin.anuncio().send(player, join(args, 2), color);
            else plugin.anuncio().start(player, color);
            return;
        }
        plugin.anuncio().send(player, join(args, 1), null);
    }

    private void barreira(CommandSender sender, String[] args) {
        if (!has(sender, "eventos.barreira")) return;
        BarreiraManager b = plugin.barreira();
        String sub = args.length < 2 ? "menu" : args[1].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "menu" -> {
                Player player = playerOnly(sender);
                if (player != null) new BarreiraMenu(plugin).open(player);
            }
            case "definir" -> {
                Player player = playerOnly(sender);
                if (player == null) return;
                if (args.length >= 3) {
                    Double size = number(args[2]);
                    if (size == null) { plugin.messages().send(sender, "barreira-valor-invalido"); return; }
                    b.setInitial(size);
                }
                b.define(player);
            }
            case "diminuir", "aumentar" -> {
                double n = b.getAmount();
                if (args.length >= 3) {
                    Double parsed = number(args[2]);
                    if (parsed == null) { plugin.messages().send(sender, "barreira-valor-invalido"); return; }
                    n = parsed;
                }
                b.change(sender, sub.equals("diminuir") ? -n : n);
            }
            case "tamanho" -> {
                Double size = args.length >= 3 ? number(args[2]) : null;
                if (size == null) { plugin.messages().send(sender, "barreira-valor-invalido"); return; }
                b.setSize(sender, size);
            }
            case "minimo" -> {
                Double size = args.length >= 3 ? number(args[2]) : null;
                if (size == null) { plugin.messages().send(sender, "barreira-valor-invalido"); return; }
                b.setMin(size);
                plugin.messages().send(sender, "barreira-minimo-definido", "minimo", BarreiraManager.num(b.getMin()));
            }
            case "auto" -> {
                String action = args.length >= 3 ? args[2].toLowerCase(Locale.ROOT) : "";
                switch (action) {
                    case "iniciar" -> b.startAuto(sender);
                    case "parar" -> b.stopAuto(sender);
                    case "config" -> {
                        
                        long seconds = args.length >= 4 ? BarreiraManager.parseDuration(args[3]) : -1;
                        Double blocks = args.length >= 5 ? number(args[4]) : null;
                        if (seconds < 1 || blocks == null || blocks < 1) {
                            plugin.messages().send(sender, "barreira-valor-invalido");
                            return;
                        }
                        b.setInterval(seconds);
                        b.setAmount((int) Math.round(blocks));
                        plugin.messages().send(sender, "barreira-auto-config",
                                "blocos", String.valueOf(b.getAmount()), "tempo", BarreiraManager.format(b.getInterval()));
                    }
                    default -> usage(sender);
                }
            }
            case "resetar" -> b.reset(sender);
            case "restaurar" -> b.restoreBackup(sender);
            case "info" -> plugin.messages().send(sender, "barreira-info",
                    "tamanho", b.currentSizeText() == null ? "-" : b.currentSizeText(),
                    "mundo", b.world().getName(),
                    "blocos", String.valueOf(b.getAmount()),
                    "tempo", BarreiraManager.format(b.getInterval()),
                    "minimo", BarreiraManager.num(b.getMin()),
                    "auto", plugin.menus().text(b.isAuto() ? "barreira-auto-ligada" : "barreira-auto-desligada"));
            default -> usage(sender);
        }
        plugin.refreshMenus();
    }

    
    private void modos(CommandSender sender, String[] args) {
        if (!has(sender, "eventos.modos")) return;
        String sub = args.length < 2 ? "menu" : args[1].toLowerCase(Locale.ROOT);
        if (sub.equals("menu")) {
            Player player = playerOnly(sender);
            if (player != null) new ModosMenu(plugin).open(player);
            return;
        }
        if (!sub.equals("pilares")) {
            usage(sender);
            return;
        }
        if (args.length == 2) {
            Player player = playerOnly(sender);
            if (player != null) new PilaresMenu(plugin).open(player);
            return;
        }
        switch (args[2].toLowerCase(Locale.ROOT)) {
            case "iniciar" -> plugin.modo().startPillars(sender);
            case "parar" -> plugin.modo().stopPillars(sender);
            case "mundo" -> {
                if (args.length < 4) {
                    usage(sender);
                    return;
                }
                plugin.modo().setPilaresWorld(args[3]);
                plugin.messages().send(sender, "modo-mundo-selecionado",
                        "mundo", plugin.modo().pilaresWorldDisplay());
            }
            case "morte" -> {
                if (args.length < 4) {
                    usage(sender);
                    return;
                }
                ModoDeathAction action = ModoDeathAction.fromKey(args[3], null);
                if (action == null) {
                    usage(sender);
                    return;
                }
                plugin.modo().setDeathAction(action);
                plugin.messages().send(sender, "modo-morte-alterada",
                        "acao", plugin.modo().deathActionLabel());
            }
            default -> usage(sender);
        }
        plugin.refreshMenus();
    }

    private Boolean toggleArg(String[] args, int index, boolean current) {
        if (args.length <= index) return !current;
        return switch (args[index].toLowerCase(Locale.ROOT)) {
            case "ligar", "on", "true" -> true;
            case "desligar", "off", "false" -> false;
            default -> null;
        };
    }

    private void esconder(CommandSender sender, String[] args) {
        if (!has(sender, "eventos.utilidades")) return;
        if (args.length < 2) {
            usage(sender);
            return;
        }
        var vis = plugin.visibilidade();
        switch (args[1].toLowerCase(Locale.ROOT)) {
            case "todos" -> {
                Boolean now = toggleArg(args, 2, vis.isHideAll());
                if (now == null) { usage(sender); return; }
                vis.setHideAll(now);
                plugin.messages().broadcast(now ? "esconder-todos-ligado" : "esconder-todos-desligado");
            }

            default -> usage(sender);
        }
        plugin.refreshMenus();
    }

    private void barra(CommandSender sender, String[] args) {
        if (!has(sender, "eventos.utilidades")) return;
        if (plugin.entrada().eventWorld() == null) {
            plugin.messages().send(sender, "entrada-sem-mundo");
            return;
        }
        Boolean current = plugin.visibilidade().locatorBar();
        if (current == null) {
            plugin.messages().send(sender, "barra-indisponivel");
            return;
        }
        Boolean now = toggleArg(args, 1, current);
        if (now == null) { usage(sender); return; }
        if (!plugin.visibilidade().setLocatorBar(now)) {
            plugin.messages().send(sender, "barra-indisponivel");
            return;
        }
        plugin.messages().send(sender, now ? "barra-ligada" : "barra-desligada");
        plugin.refreshMenus();
    }

    @SuppressWarnings("deprecation")
    private void whitelist(CommandSender sender, String[] args) {
        if (!has(sender, "eventos.entrada")) return;
        String sub = args.length < 2 ? "menu" : args[1].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "menu" -> {
                Player player = playerOnly(sender);
                if (player != null) new WhitelistMenu(plugin, null, 0).open(player);
            }
            case "permitir", "remover" -> {
                if (args.length < 3) { usage(sender); return; }
                Player online = Bukkit.getPlayerExact(args[2]);
                OfflinePlayer target = online != null ? online : Bukkit.getOfflinePlayer(args[2]);
                if (sub.equals("permitir")) plugin.whitelist().permit(sender, target);
                else plugin.whitelist().remove(sender, target);
            }
            case "limpar" -> plugin.whitelist().clearTemp(sender);
            default -> usage(sender);
        }
        plugin.refreshMenus();
    }

    
    private void entrar(CommandSender sender) {
        Player player = playerOnly(sender);
        if (player == null) return;
        Location destination = plugin.entrada().destination();
        if (destination == null) {
            plugin.messages().send(player, "entrada-sem-mundo");
            return;
        }
        if (!plugin.entrada().canEnter(player)) {
            plugin.messages().send(player, "entrada-mundo-negada");
            return;
        }
        player.teleport(destination);
        plugin.messages().send(player, "entrada-entrou");
    }

    private void entidades(CommandSender sender, String[] args) {
        if (!has(sender, "eventos.utilidades")) return;
        if (plugin.entrada().eventWorld() == null) {
            plugin.messages().send(sender, "entrada-sem-mundo");
            return;
        }
        String sub = args.length < 2 ? "evento" : args[1].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "evento", "limpar" -> plugin.messages().send(sender, "limpeza-evento",
                    "quantidade", String.valueOf(plugin.limpeza().cleanTracked()));
            case "todos" -> plugin.messages().send(sender, "limpeza-todos",
                    "quantidade", String.valueOf(plugin.limpeza().cleanAllMobs()));
            case "itens" -> plugin.messages().send(sender, "limpeza-itens",
                    "quantidade", String.valueOf(plugin.limpeza().cleanItems()));
            default -> usage(sender);
        }
    }

    private Double number(String text) {
        try {
            double v = Double.parseDouble(text);
            return v > 0 ? v : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private void revive(CommandSender sender, String[] args) {
        if (!has(sender, "eventos.gerir")) return;
        if (args.length < 2) {
            Player player = playerOnly(sender);
            if (player != null) new ReviveMenu(plugin, null, 0).open(player);
            return;
        }
        if (args[1].equalsIgnoreCase("todos")) plugin.players().reviveAll(true);
        else plugin.players().reviveByName(sender, args[1]);
        plugin.refreshMenus();
    }

    

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> options = new ArrayList<>();
        if (args.length == 1) {
            options.addAll(SUBS);
        } else if (args.length == 2) {
            switch (args[0].toLowerCase(Locale.ROOT)) {
                case "times" -> options.addAll(List.of("ativar", "desativar", "sortear"));
                case "cooldown" -> options.addAll(List.of("30", "60", "120", "300", "parar"));
                case "entrada" -> options.addAll(List.of("abrir", "fechar"));
                case "spawn" -> options.addAll(List.of("definir", "ir", "todos"));
                case "espectador" -> options.addAll(List.of("definir", "ir"));
                case "morte" -> options.addAll(List.of("espectador", "kick"));
                case "kit" -> options.addAll(List.of("menu", "listar", "criar", "dar", "editar", "renomear", "apagar"));
                case "arena" -> options.addAll(List.of("menu", "bloco", "tamanho", "teto", "chao", "teto-barreira", "criar", "remover", "info"));
                case "acesso" -> options.addAll(List.of("dar", "remover", "grupo"));
                case "anunciar" -> options.addAll(List.of("black", "dark_blue", "dark_green", "dark_aqua",
                        "dark_red", "dark_purple", "gold", "gray", "dark_gray", "blue", "green", "aqua",
                        "red", "light_purple", "yellow", "white", "0", "1", "2", "3", "4", "5", "6",
                        "7", "8", "9", "a", "b", "c", "d", "e", "f"));
                case "esconder" -> options.addAll(List.of("todos", "nicks"));

                case "barra" -> options.addAll(List.of("ligar", "desligar"));
                case "whitelist" -> options.addAll(List.of("menu", "permitir", "remover", "limpar"));
                case "entidades" -> options.addAll(List.of("evento", "todos", "itens"));
                case "barreira" -> options.addAll(List.of("menu", "definir", "diminuir", "aumentar", "tamanho",
                        "minimo", "auto", "resetar", "restaurar", "info"));
                case "modos" -> options.addAll(List.of("menu", "pilares"));
                case "revive" -> {
                    options.add("todos");
                    options.addAll(plugin.players().eliminatedNames());
                    for (Player p : Bukkit.getOnlinePlayers()) options.add(p.getName());
                }
                default -> { }
            }
        } else if (args.length == 3) {
            String first = args[0].toLowerCase(Locale.ROOT);
            String second = args[1].toLowerCase(Locale.ROOT);
            if (first.equals("kit") && List.of("dar", "editar", "renomear", "apagar").contains(second)) {
                options.addAll(plugin.kits().ids());
            } else if (first.equals("acesso") && second.equals("grupo")) {
                options.addAll(List.of("dar", "remover"));
            } else if (first.equals("acesso")) {
                for (Player p : Bukkit.getOnlinePlayers()) options.add(p.getName());
            } else if (first.equals("esconder")) {
                options.addAll(List.of("ligar", "desligar"));
            } else if (first.equals("whitelist") && (second.equals("permitir") || second.equals("remover"))) {
                for (Player p : Bukkit.getOnlinePlayers()) options.add(p.getName());
            } else if (first.equals("barreira") && second.equals("auto")) {
                options.addAll(List.of("iniciar", "parar", "config"));
            } else if (first.equals("arena") && second.equals("bloco")) {
                options.addAll(List.of("stone_bricks", "glass", "barrier", "obsidian"));
            } else if (first.equals("modos") && second.equals("pilares")) {
                options.addAll(List.of("iniciar", "parar", "mundo", "morte"));
            }
        } else if (args.length == 4 && args[0].equalsIgnoreCase("modos")
                && args[1].equalsIgnoreCase("pilares") && args[2].equalsIgnoreCase("mundo")) {
            for (org.bukkit.World world : Bukkit.getWorlds()) options.add(world.getName());
        } else if (args.length == 4 && args[0].equalsIgnoreCase("modos")
                && args[1].equalsIgnoreCase("pilares") && args[2].equalsIgnoreCase("morte")) {
            options.addAll(List.of("pilar", "espectador", "evento", "lobby"));
        } else if (args.length == 4 && args[0].equalsIgnoreCase("barreira") && args[2].equalsIgnoreCase("config")) {
            options.addAll(List.of("1s", "10s", "30s", "1m", "5m", "1h"));
        } else if (args.length == 4 && args[0].equalsIgnoreCase("kit") && args[1].equalsIgnoreCase("dar")) {
            options.add("todos");
            for (Player p : Bukkit.getOnlinePlayers()) options.add(p.getName());
        }
        String prefix = args[args.length - 1].toLowerCase(Locale.ROOT);
        options.removeIf(option -> !option.toLowerCase(Locale.ROOT).startsWith(prefix));
        return options;
    }
}
