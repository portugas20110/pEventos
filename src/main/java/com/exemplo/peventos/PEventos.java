package com.exemplo.peventos;

import com.exemplo.peventos.command.EventoCommand;
import com.exemplo.peventos.config.MenuConfig;
import com.exemplo.peventos.config.MessageManager;
import com.exemplo.peventos.data.EventoState;
import com.exemplo.peventos.gui.BaseMenu;
import com.exemplo.peventos.listener.AnuncioListener;
import com.exemplo.peventos.listener.EntidadeListener;
import com.exemplo.peventos.listener.EntradaListener;
import com.exemplo.peventos.listener.EntradaMundoListener;
import com.exemplo.peventos.listener.MenuListener;
import com.exemplo.peventos.listener.PesquisaListener;
import com.exemplo.peventos.listener.PlayerListener;
import com.exemplo.peventos.listener.RulesListener;
import com.exemplo.peventos.manager.AcessoManager;
import com.exemplo.peventos.manager.AnuncioManager;
import com.exemplo.peventos.manager.ArenaManager;
import com.exemplo.peventos.manager.BarreiraManager;
import com.exemplo.peventos.manager.CooldownManager;
import com.exemplo.peventos.manager.EntradaManager;
import com.exemplo.peventos.manager.KitManager;
import com.exemplo.peventos.manager.LimpezaManager;
import com.exemplo.peventos.manager.ModoManager;
import com.exemplo.peventos.manager.VisibilidadeManager;

import com.exemplo.peventos.manager.WhitelistManager;
import com.exemplo.peventos.manager.PesquisaManager;
import com.exemplo.peventos.manager.PlayerManager;
import com.exemplo.peventos.manager.TimeManager;
import org.bukkit.command.PluginCommand;
import org.bukkit.inventory.Inventory;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;






public final class PEventos extends JavaPlugin {

    private MessageManager messages;
    private MenuConfig menus;
    private EventoState state;
    private TimeManager teams;
    private CooldownManager cooldown;
    private KitManager kits;
    private PlayerManager players;
    private EntradaManager entrada;
    private ArenaManager arena;
    private AcessoManager acesso;
    private AnuncioManager anuncio;
    private PesquisaManager pesquisa;
    private BarreiraManager barreira;
    private VisibilidadeManager visibilidade;
    private WhitelistManager whitelist;
    private LimpezaManager limpeza;
    private ModoManager modo;


    private final Map<Inventory, BaseMenu> openMenus = new IdentityHashMap<>();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        messages = new MessageManager(this);
        menus = new MenuConfig(this);
        state = new EventoState(this);
        teams = new TimeManager(this);
        cooldown = new CooldownManager(this);
        kits = new KitManager(this);
        players = new PlayerManager(this);
        entrada = new EntradaManager(this);
        arena = new ArenaManager(this);
        acesso = new AcessoManager(this);
        anuncio = new AnuncioManager(this);
        pesquisa = new PesquisaManager(this);
        barreira = new BarreiraManager(this);
        visibilidade = new VisibilidadeManager(this);
        whitelist = new WhitelistManager(this);
        limpeza = new LimpezaManager(this);
        modo = new ModoManager(this);
        
        getServer().getMessenger().registerOutgoingPluginChannel(this, "BungeeCord");

        getServer().getPluginManager().registerEvents(new MenuListener(this), this);
        getServer().getPluginManager().registerEvents(new RulesListener(this), this);
        getServer().getPluginManager().registerEvents(new PlayerListener(this), this);
        getServer().getPluginManager().registerEvents(new AnuncioListener(this), this);
        getServer().getPluginManager().registerEvents(new PesquisaListener(this), this);
        getServer().getPluginManager().registerEvents(new EntidadeListener(this), this);
        getServer().getPluginManager().registerEvents(new EntradaListener(this), this);
        getServer().getPluginManager().registerEvents(new EntradaMundoListener(this), this);

        PluginCommand command = getCommand("evento");
        if (command != null) {
            EventoCommand executor = new EventoCommand(this);
            command.setExecutor(executor);
            command.setTabCompleter(executor);
        }
        visibilidade.refreshVisibility();
        visibilidade.refreshNicks();
        getLogger().info("pEventos ativado.");
    }

    @Override
    public void onDisable() {
        closeAllMenus();
        if (cooldown != null) cooldown.stopQuiet();
        if (teams != null) teams.deactivateQuiet();
        if (visibilidade != null) visibilidade.shutdown();
        if (anuncio != null) anuncio.cancelAll();
        if (pesquisa != null) pesquisa.cancelAll();
        if (barreira != null) {
            barreira.stopAutoQuiet();
            barreira.cancelBackup();
            barreira.cancelEnforcement();
        }
        if (modo != null) modo.shutdown();
    }

    

    public void registerMenu(Inventory inventory, BaseMenu menu) {
        openMenus.put(inventory, menu);
    }

    public void unregisterMenu(Inventory inventory) {
        openMenus.remove(inventory);
    }

    
    public BaseMenu menuOf(Inventory inventory) {
        return openMenus.get(inventory);
    }

    public void refreshMenus() {
        for (BaseMenu menu : new ArrayList<>(openMenus.values())) {
            menu.build();
        }
    }

    
    public void closeAllMenus() {
        List<BaseMenu> list = new ArrayList<>(openMenus.values());
        openMenus.clear();
        for (BaseMenu menu : list) {
            menu.closeForViewer();
        }
    }

    

    public void reloadAll() {
        reloadConfig();
        messages.reload();
        menus.reload();
        refreshMenus();
    }

    public void resetEvent() {
        if (modo != null) modo.stopPillarsQuiet();
        state.resetAll();
        teams.deactivateQuiet();
        cooldown.stopQuiet();
        barreira.stopAutoQuiet();
        visibilidade.disableAll();
        players.reviveAll(false);
        refreshMenus();
        messages.broadcast("evento-resetado");
    }

    

    public MessageManager messages() { return messages; }
    public MenuConfig menus() { return menus; }
    public EventoState state() { return state; }
    public TimeManager teams() { return teams; }
    public CooldownManager cooldown() { return cooldown; }
    public KitManager kits() { return kits; }
    public PlayerManager players() { return players; }
    public EntradaManager entrada() { return entrada; }
    public ArenaManager arena() { return arena; }
    public AcessoManager acesso() { return acesso; }
    public AnuncioManager anuncio() { return anuncio; }
    public PesquisaManager pesquisa() { return pesquisa; }
    public BarreiraManager barreira() { return barreira; }
    public VisibilidadeManager visibilidade() { return visibilidade; }
    public WhitelistManager whitelist() { return whitelist; }
    public LimpezaManager limpeza() { return limpeza; }
    public ModoManager modo() { return modo; }

}