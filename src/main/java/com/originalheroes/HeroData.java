package com.originalheroes;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;

/** Server side hero progress. Stored in persisted NBT so it survives death. */
public final class HeroData {
    private static final String KEY = "originalheroes";

    public static CompoundTag tag(Player p) {
        CompoundTag root = p.getPersistentData();
        if (!root.contains(Player.PERSISTED_NBT_TAG)) root.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        CompoundTag persisted = root.getCompound(Player.PERSISTED_NBT_TAG);
        if (!persisted.contains(KEY)) persisted.put(KEY, new CompoundTag());
        return persisted.getCompound(KEY);
    }

    public static Hero hero(Player p) { return Hero.byIndex(tag(p).getInt("hero")); }
    public static void setHero(Player p, Hero h) { tag(p).putInt("hero", h.ordinal()); }

    // Progress is kept separately for every hero.
    public static int level(Player p, Hero h) { return Math.max(1, tag(p).getInt(h.id + "_level")); }
    public static int kills(Player p, Hero h) { return tag(p).getInt(h.id + "_kills"); }
    public static int uses(Player p, Hero h) { return tag(p).getInt(h.id + "_uses"); }

    public static void addKill(Player p, Hero h) { tag(p).putInt(h.id + "_kills", kills(p, h) + 1); }
    public static void addUse(Player p, Hero h) { tag(p).putInt(h.id + "_uses", uses(p, h) + 1); }

    /** Quest target (kills and ability uses) needed to leave the given level. */
    public static int goal(int level) { return level == 1 ? 10 : 25; }

    public static boolean questDone(Player p, Hero h) {
        int l = level(p, h);
        return l < 3 && kills(p, h) >= goal(l) && uses(p, h) >= goal(l);
    }

    public static void levelUp(Player p, Hero h) {
        tag(p).putInt(h.id + "_level", level(p, h) + 1);
        tag(p).putInt(h.id + "_kills", 0);
        tag(p).putInt(h.id + "_uses", 0);
    }
}
