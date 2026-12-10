package com.exemplo.peventos.model;

public enum DeathAction {

    ESPECTADOR("espectador"),
    KICK("kick");

    private final String key;

    DeathAction(String key) {
        this.key = key;
    }

    public String getKey() {
        return key;
    }

    public DeathAction next() {
        DeathAction[] all = values();
        return all[(ordinal() + 1) % all.length];
    }

    public static DeathAction fromKey(String text, DeathAction def) {
        if (text == null) return def;
        for (DeathAction action : values()) {
            if (action.key.equalsIgnoreCase(text) || action.name().equalsIgnoreCase(text)) {
                return action;
            }
        }
        return def;
    }
}
