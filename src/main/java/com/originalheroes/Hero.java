package com.originalheroes;

public enum Hero {
    NONE("none"), SURYA("surya"), PRAHARI("prahari"), BEL("bel"), VAJRA("vajra");

    public final String id;
    Hero(String id) { this.id = id; }

    public static Hero byIndex(int i) {
        return i >= 0 && i < values().length ? values()[i] : NONE;
    }
}
