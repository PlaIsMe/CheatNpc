package com.pla.cheat_npc.combat.limb;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Bindings to Limb by Limb 0.4.2. The native mod owns the hold, tear and effects. */
final class LimbNative {
    private final Method canBeGrabbed;
    private final Method isHeld;
    private final Method plan;
    private final Method tearable;
    private final Method splits;
    private final Method missing;
    private final Method request;
    private final Method letGo;
    private final Field holds;
    private final Field grabber;
    private final Field tearing;
    private final Field splitting;
    private final Constructor<?> action;
    private final Object grabAction;
    private final Object tearAction;
    private final Object splitAction;
    private final Object head, rightArm, leftArm;
    final double reach;

    LimbNative() throws ReflectiveOperationException {
        Class<?> grabs = type("server.Grabs");
        Class<?> hold = type("server.Grabs$Hold");
        Class<?> payload = type("network.GrabActionPayload");
        Class<?> actionType = type("network.GrabActionPayload$Action");
        Class<?> limb = type("limb.Limb");
        Class<?> bodies = type("limb.LimbBodies");
        canBeGrabbed = bodies.getMethod("canBeGrabbed", Entity.class);
        isHeld = grabs.getMethod("isHeld", Entity.class);
        plan = bodies.getMethod("plan", Entity.class);
        tearable = type("limb.BodyPlan").getMethod("tearable");
        splits = type("limb.BodyPlan").getMethod("splits");
        missing = type("server.EntityLimbs").getMethod("missing", LivingEntity.class);
        request = grabs.getMethod("request", ServerPlayer.class, payload);
        letGo = grabs.getMethod("letGo", ServerPlayer.class);
        holds = field(grabs, "HOLDS");
        grabber = field(hold, "grabber");
        tearing = field(hold, "tearing");
        splitting = field(hold, "splitting");
        action = payload.getConstructor(actionType, int.class, limb);
        grabAction = actionType.getField("GRAB").get(null);
        tearAction = actionType.getField("TEAR").get(null);
        splitAction = actionType.getField("SPLIT").get(null);
        head = limb.getField("HEAD").get(null);
        rightArm = limb.getField("RIGHT_ARM").get(null);
        leftArm = limb.getField("LEFT_ARM").get(null);
        reach = type("grab.GrabTuning").getField("REACH").getDouble(null) + field(grabs, "REACH_SLACK").getDouble(null);
    }

    boolean canGrab(LivingEntity victim) {
        return (boolean) invoke(canBeGrabbed, null, victim);
    }

    boolean isHeld(Entity entity) {
        return (boolean) invoke(isHeld, null, entity);
    }

    Object hold(LimbGrabber player) {
        Object hold = ((Map<?, ?>) read(holds, null)).get(player.getUUID());
        return hold != null && read(grabber, hold) == player ? hold : null;
    }

    Object tearing(Object hold) {
        return read(tearing, hold);
    }

    boolean splitting(Object hold) {
        return (boolean) read(splitting, hold);
    }

    boolean canSplit(LimbGrabber player, LivingEntity victim) {
        if (victim.isBaby() || !(boolean) invoke(splits, invoke(plan, null, victim))) return false;
        Set<?> arms = (Set<?>) invoke(missing, null, player);
        return !arms.contains(rightArm) && !arms.contains(leftArm) && !((Set<?>) invoke(missing, null, victim)).contains(head);
    }

    void split(LimbGrabber player, LivingEntity victim) {
        request(player, splitAction, victim.getId(), null);
    }

    List<Object> availableLimbs(LivingEntity victim) {
        Set<?> gone = (Set<?>) invoke(missing, null, victim);
        Set<?> possible = (Set<?>) invoke(tearable, invoke(plan, null, victim));
        List<Object> limbs = new ArrayList<>();
        for (Object limb : possible) {
            if (!gone.contains(limb)) limbs.add(limb);
        }
        return limbs;
    }

    void grab(LimbGrabber player, LivingEntity victim) {
        request(player, grabAction, victim.getId(), null);
    }

    void tear(LimbGrabber player, LivingEntity victim, Object limb) {
        request(player, tearAction, victim.getId(), limb);
    }

    void release(LimbGrabber player) {
        invoke(letGo, null, player);
    }

    private void request(LimbGrabber player, Object kind, int target, Object limb) {
        try {
            invoke(request, null, player, action.newInstance(kind, target, limb));
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException("Could not send Limb by Limb action", error);
        }
    }

    private static Class<?> type(String name) throws ClassNotFoundException {
        return Class.forName("fr.limbbylimb." + name);
    }

    private static Field field(Class<?> owner, String name) throws ReflectiveOperationException {
        Field field = owner.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    private static Object read(Field field, Object receiver) {
        try {
            return field.get(receiver);
        } catch (IllegalAccessException error) {
            throw new IllegalStateException("Could not read Limb by Limb's hold", error);
        }
    }

    private static Object invoke(Method method, Object receiver, Object... args) {
        try {
            return method.invoke(receiver, args);
        } catch (InvocationTargetException error) {
            if (error.getCause() instanceof RuntimeException runtime) throw runtime;
            throw new IllegalStateException("Limb by Limb action failed", error.getCause());
        } catch (IllegalAccessException error) {
            throw new IllegalStateException("Could not call Limb by Limb", error);
        }
    }
}
