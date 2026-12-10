package com.exemplo.peventos.model;

import java.util.ArrayList;
import java.util.List;

public enum EventoOption {

    PVP("pvp", true),
    MOBS("mobs", true),
    FOGO("fogo", true),
    QUEDA("queda", true),
    FOME("fome", true),
    REGEN("regen", true),
    AFOGAMENTO("afogamento", true),
    MANTER_INVENTARIO("manter-inventario", false),
    QUEBRAR("quebrar", true),
    COLOCAR("colocar", true),
    INTERACAO("interacao", true),
    EXPLOSAO("explosao", true),
    CLIMA("clima", true),
    SPAWN_MOBS("spawn-mobs", true),
    DROPAR("dropar", true),
    CHAT("chat", true),
    MOVIMENTO("movimento", true),
    ELIMINACAO("eliminacao", false);

    private final String key;
    private final boolean defaultValue;

    EventoOption(String key, boolean defaultValue) {
        this.key = key;
        this.defaultValue = defaultValue;
    }

    public String getKey() {
        return key;
    }

    public boolean getDefaultValue() {
        return defaultValue;
    }

    public boolean isRule() {
        return this != ELIMINACAO;
    }

    public static List<EventoOption> rules() {
        List<EventoOption> list = new ArrayList<>();
        for (EventoOption option : values()) {
            if (option.isRule()) list.add(option);
        }
        return list;
    }
}
