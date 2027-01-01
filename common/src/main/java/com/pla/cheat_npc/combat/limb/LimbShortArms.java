package com.pla.cheat_npc.combat.limb;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/** Limits native short-arm geometry to the current NPC render or passenger update. */
public final class LimbShortArms {
    private static final ThreadLocal<Boolean> VIEW = new ThreadLocal<>();
    private static final ThreadLocal<Boolean> SHORT = new ThreadLocal<>();

    private LimbShortArms() {}

    public static boolean longArms(boolean nativeSetting) {
        Boolean view = VIEW.get();
        return view != null ? view : !Boolean.TRUE.equals(SHORT.get()) && nativeSetting;
    }

    public static Boolean setView(Boolean longArms) {
        Boolean previous = VIEW.get();
        if (longArms == null) VIEW.remove();
        else VIEW.set(longArms);
        return previous;
    }

    // Real players need the native hold distance for the first-person victim camera.
    public static void begin(Entity victim) {
        SHORT.set(!(victim instanceof Player));
    }

    public static void end() {
        SHORT.remove();
    }
}
