package com.pla.cheat_npc.combat.tenrings;

import net.minecraft.server.level.ServerPlayer;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;

/** The 0.18.0 Forge and Fabric releases share these package-private entry points. */
final class DoomsdayNative {
    private final Method toggle;
    private final Method impact;
    private final Method end;
    private final Method send;
    private final Field active;
    private final Field jobs;
    private final Field id;
    private final Field age;

    DoomsdayNative() throws ReflectiveOperationException {
        Class<?> collapse = Class.forName("dev.tenrings.Collapse");
        Class<?> tenRings = Class.forName("dev.tenrings.TenRings");
        Class<?> cast = Class.forName("dev.tenrings.TenRings$Cast");
        toggle = method(collapse, "toggle", ServerPlayer.class);
        impact = method(collapse, "impact", ServerPlayer.class, long.class);
        end = method(collapse, "end");
        send = method(tenRings, "send", ServerPlayer.class, cast);
        active = field(collapse, "active");
        jobs = field(collapse, "jobs");
        id = field(collapse, "id");
        age = field(collapse, "age");
    }

    Object start(DoomsdayCaster proxy) {
        invoke(toggle, null, proxy);
        return ((Map<?, ?>) read(active, null)).get(proxy.getUUID());
    }

    long id(Object cast) {
        return (long) read(id, cast);
    }

    int age(Object cast) {
        return (int) read(age, cast);
    }

    void impact(DoomsdayCaster caster, long castId) {
        invoke(impact, null, caster, castId);
    }

    boolean hasTerrainWork(Object cast) {
        return ((Collection<?>) read(jobs, null)).contains(cast);
    }

    void stopTerrainWork(Object cast) {
        ((Collection<?>) read(jobs, null)).remove(cast);
    }

    void end(Object cast, boolean interrupted) {
        if (interrupted) stopTerrainWork(cast);
        invoke(end, cast);
    }

    void send(ServerPlayer viewer, Object packet) {
        invoke(send, null, viewer, packet);
    }

    boolean hasPlayerCast(UUID player) {
        return ((Map<?, ?>) read(active, null)).containsKey(player);
    }

    private static Method method(Class<?> owner, String name, Class<?>... parameters) throws ReflectiveOperationException {
        Method method = owner.getDeclaredMethod(name, parameters);
        method.setAccessible(true);
        return method;
    }

    private static Field field(Class<?> owner, String name) throws ReflectiveOperationException {
        Field field = owner.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    private static Object read(Field field, Object owner) {
        try {
            return field.get(owner);
        } catch (IllegalAccessException failure) {
            throw new IllegalStateException("Could not read Ten Rings cast state", failure);
        }
    }

    private static void invoke(Method method, Object owner, Object... args) {
        try {
            method.invoke(owner, args);
        } catch (InvocationTargetException failure) {
            if (failure.getCause() instanceof RuntimeException runtime) throw runtime;
            throw new IllegalStateException("Ten Rings rejected " + method.getName(), failure.getCause());
        } catch (IllegalAccessException failure) {
            throw new IllegalStateException("Could not call Ten Rings " + method.getName(), failure);
        }
    }
}
