package com.originalheroes.client;

import com.originalheroes.Hero;
import com.originalheroes.Network;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

public final class ClientData {
    public static final class State {
        public Hero hero = Hero.NONE;
        public int level = 1, kills, uses, anim, animStart;
        public boolean flying;
    }

    private static final Map<Integer, State> STATES = new HashMap<>();
    /** Used by the select screen to show each hero on the player model. */
    public static Hero preview = null;
    /** True while the first person arms are drawn, so body poses are not applied to them. */
    public static boolean firstPerson = false;

    /** Animation length in ticks. */
    public static float length(int anim) {
        return switch (anim) {
            case 5 -> 40;
            case 6 -> 20;
            case 7, 8 -> 24;
            default -> 14;
        };
    }

    /** 0..1 progress of the running ability animation, or -1 if none. */
    public static float progress(Entity e, float partialTick) {
        State s = get(e);
        if (s.anim == 0) return -1;
        float t = (e.tickCount + partialTick - s.animStart) / length(s.anim);
        return t < 0 || t > 1 ? -1 : t;
    }

    public static State get(Entity e) { return STATES.computeIfAbsent(e.getId(), k -> new State()); }

    public static Hero hero(Entity e) { return preview != null ? preview : get(e).hero; }

    public static void sync(Network.Sync m) {
        State s = STATES.computeIfAbsent(m.entity(), k -> new State());
        s.hero = Hero.byIndex(m.hero());
        s.level = m.level();
        s.kills = m.kills();
        s.uses = m.uses();
        s.flying = m.flying();
    }

    public static void anim(Network.Anim m) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        Entity e = level.getEntity(m.entity());
        if (e == null) return;
        State s = get(e);
        s.anim = m.anim();
        s.animStart = e.tickCount;
    }

    public static void openSelect() { Minecraft.getInstance().setScreen(new HeroSelectScreen()); }

    public static void clear() { STATES.clear(); }
}
