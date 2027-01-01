package com.pla.cheat_npc.combat.limb;

import dev.architectury.platform.Platform;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Optional;

/** Uses the same readiness and per-player switches as YSM's player renderer. */
public final class LimbYsmPlayers {
    private static Bindings bindings;
    private static boolean unavailable;

    private LimbYsmPlayers() {}

    public static boolean renders(Entity entity) {
        if (!(entity instanceof Player player) || player.isSpectator() || unavailable || !LimbYsmPose.available()) return false;
        try {
            if (bindings == null) bindings = new Bindings();
            return bindings.renders(player);
        } catch (ReflectiveOperationException | LinkageError failure) {
            unavailable = true;
            return false;
        }
    }

    private static final class Bindings {
        private final Method available, getSetting, attachment, ready;
        private final Field disableSelf, disableOthers;

        Bindings() throws ReflectiveOperationException {
            available = type("YesSteveModel").getMethod("isAvailable");
            boolean fabric = Platform.isFabric();
            Class<?> config = type(fabric ? "oOoOoo0000O0oO0oO0ooooO0" : "oOOoO0O0ooOo00O0o0OOOo0O");
            disableSelf = config.getField(fabric ? "ooOoOOO00Oo0o0oO0Ooo0oO0" : "OO000o0ooOooooOOOOO0Ooo0");
            disableOthers = config.getField(fabric ? "ooOo0o0o0oOoOoOOOo0o0o00" : "OOo0o0000Ooo0o00OO0oOOoO");
            getSetting = disableSelf.getType().getMethod("get");
            Class<?> playerAnimation = type(fabric ? "oo0ooOoOO00ooO0OoOOoOoOo" : "OoooO0OO0000O00oo0Oo00OO");
            attachment = fabric ? Player.class.getMethod("ooOo0o0o0oOoOoOOOo0o0o00")
                    : playerAnimation.getMethod("oOoo00O0o0oO0o0oO00OO0O0", Player.class);
            ready = playerAnimation.getMethod(fabric ? "oO0OOo00OoOoo0o0oo0o00O0" : "oOooO00OOooOO0ooo000o0o0");
        }

        boolean renders(Player player) throws ReflectiveOperationException {
            if (!Boolean.TRUE.equals(available.invoke(null))) return false;
            Field disabled = player == Minecraft.getInstance().player ? disableSelf : disableOthers;
            if (Boolean.TRUE.equals(getSetting.invoke(disabled.get(null)))) return false;
            Object data = Platform.isFabric() ? attachment.invoke(player) : attachment.invoke(null, player);
            Object animation = ((Optional<?>) data).orElse(null);
            return animation != null && Boolean.TRUE.equals(ready.invoke(animation));
        }

        private static Class<?> type(String name) throws ClassNotFoundException {
            return Class.forName("com.elfmcys.yesstevemodel." + name);
        }
    }
}
