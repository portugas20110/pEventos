package com.exemplo.peventos.model;

public enum ModoDeathAction {

    PILAR("pilar"),
    ESPECTADOR("espectador"),
    EVENTO("evento"),
    LOBBY("lobby");

    private final String key;

    ModoDeathAction(String key) {
        this.key = key;
    }

    public String getKey() {
        return key;
    }

    public ModoDeathAction next() {
        ModoDeathAction[] all = values();
        return all[(ordinal() + 1) % all.length];
    }

    public static ModoDeathAction fromKey(String text, ModoDeathAction def) {
        if (text == null) return def;
        for (ModoDeathAction action : values()) {
            if (action.key.equalsIgnoreCase(text) || action.name().equalsIgnoreCase(text)) {
                return action;
            }
        }
        return def;
    }
}
