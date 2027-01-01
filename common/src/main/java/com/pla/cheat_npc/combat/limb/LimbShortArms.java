package com.pla.cheat_npc.combat.limb;

/** Limits native short-arm geometry to the current NPC render or passenger update. */
public final class LimbShortArms {
    private static final ThreadLocal<Boolean> VIEW = new ThreadLocal<>();
    private static final ThreadLocal<Integer> DEPTH = new ThreadLocal<>();

    private LimbShortArms() {}

    public static boolean longArms(boolean nativeSetting) {
        Boolean view = VIEW.get();
        return view != null ? view : DEPTH.get() == null && nativeSetting;
    }

    public static Boolean setView(Boolean longArms) {
        Boolean previous = VIEW.get();
        if (longArms == null) VIEW.remove();
        else VIEW.set(longArms);
        return previous;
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
