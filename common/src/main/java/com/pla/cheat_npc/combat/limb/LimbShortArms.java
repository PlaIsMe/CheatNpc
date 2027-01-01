package com.pla.cheat_npc.combat.limb;

/** Limits native short-arm geometry to the current NPC render or passenger update. */
public final class LimbShortArms {
    private static final ThreadLocal<Integer> DEPTH = new ThreadLocal<>();

    private LimbShortArms() {}

    public static boolean active() {
        return DEPTH.get() != null;
    }

    public static void begin() {
        Integer depth = DEPTH.get();
        DEPTH.set(depth == null ? 1 : depth + 1);
    }

    public static void end() {
        Integer depth = DEPTH.get();
        if (depth == null || depth <= 1) DEPTH.remove();
        else DEPTH.set(depth - 1);
    }
}
