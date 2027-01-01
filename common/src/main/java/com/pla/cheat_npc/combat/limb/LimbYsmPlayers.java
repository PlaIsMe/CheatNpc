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
            if (bindings == null) bindings = new Bindings(Platform.isFabric());
            return bindings.renders(player);
        } catch (ReflectiveOperationException | LinkageError failure) {
            unavailable = true;
            return false;
        }
    }

    private static final class Bindings {
        private final Method available, getSetting, attachment, resolve, ready;
        private final Field disableSelf, disableOthers;
        private final Object capability;

        Bindings(boolean fabric) throws ReflectiveOperationException {
            available = type("YesSteveModel").getMethod("isAvailable");
            Class<?> config = type(fabric ? "oooOOOooo0Oo000OooO00o0o" : "OoOoOOoOOoOo0OooOOoO00Oo");
            disableSelf = config.getField(fabric ? "o0OOoooO000O0O0oo0O0o00o" : "O00OOOooOoooOoo0o0o0oO0O");
            disableOthers = config.getField(fabric ? "Ooo0OOoO0oooOoO0OoOo0Oo0" : "oOOOo0OOO0ooooo0O00OO0o0");
            getSetting = disableSelf.getType().getMethod("get");
            ready = type(fabric ? "ooO0OOoo0o0OoO00oOO0o0o0" : "o0OOO0o0o0OOo000oO00o00O")
                    .getMethod(fabric ? "O0ooOOO0O0o0OO0OOo0Ooo0O" : "o0ooooOo0o000OOo0oO00OoO");
            if (fabric) {
                attachment = Player.class.getMethod("o00O00o0Oo0O0oOO00oOOOO0");
                capability = null;
                resolve = null;
            } else {
                Field key = type("O0OooOo0oOOoOoOoOooO000o").getField("Oo0Oo0o00O00Oo0OOoOOoooo");
                capability = key.get(null);
                attachment = Player.class.getMethod("getCapability", key.getType());
                resolve = attachment.getReturnType().getMethod("resolve");
            }
        }

        boolean renders(Player player) throws ReflectiveOperationException {
            if (!Boolean.TRUE.equals(available.invoke(null))) return false;
            Field disabled = player == Minecraft.getInstance().player ? disableSelf : disableOthers;
            if (Boolean.TRUE.equals(getSetting.invoke(disabled.get(null)))) return false;
            Object result = capability == null ? attachment.invoke(player) : resolve.invoke(attachment.invoke(player, capability));
            Object animation = ((Optional<?>) result).orElse(null);
            return animation != null && Boolean.TRUE.equals(ready.invoke(animation));
        }

        private static Class<?> type(String name) throws ClassNotFoundException {
            return Class.forName("com.elfmcys.yesstevemodel." + name);
        }
    }
}
