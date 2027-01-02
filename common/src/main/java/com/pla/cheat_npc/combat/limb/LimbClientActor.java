package com.pla.cheat_npc.combat.limb;

import com.pla.cheat_npc.combat.NpcDisplay;
import com.pla.cheat_npc.CheatNpc;
import com.pla.smart_npc.entity.PlayerNpcEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

public final class LimbClientActor {
    private LimbClientActor() {}

    // EMF packs can move all cubes into custom children. Limb by Limb reads the
    // mob's own root parts for its pose, detached geometry and texture lookup.
    public static void registerMobModels() {
        try {
            Class<?> api = Class.forName("traben.entity_model_features.EMFAnimationApi");
            Function<Object, Boolean> vanilla = entity -> entity instanceof Mob mob && !(mob instanceof PlayerNpcEntity) && hasScene(mob);
            api.getMethod("registerVanillaModelCondition", Function.class).invoke(null, vanilla);
        } catch (ReflectiveOperationException | LinkageError error) {
            CheatNpc.LOGGER.warn("Could not register the Limb by Limb mob model condition with EMF", error);
        }
    }

    public static Entity grabber(Entity entity) {
        return entity instanceof PlayerNpcEntity npc && ClientBindings.SUPPORTED ? NpcDisplay.of(npc) : entity;
    }

    public static boolean hasScene(Entity entity) {
        return ClientBindings.hasScene(entity);
    }

    static Set<?> missingParts(Entity entity) {
        if (ClientBindings.MISSING == null) return Set.of();
        try {
            return (Set<?>) ClientBindings.MISSING.invoke(null, entity);
        } catch (ReflectiveOperationException error) {
            return Set.of();
        }
    }

    public static boolean firstPersonGrab(Player grabber) {
        Minecraft mc = Minecraft.getInstance();
        return grabber == mc.player && mc.getCameraEntity() == grabber && mc.options.getCameraType().isFirstPerson();
    }

    public static boolean isDisplay(Entity entity) {
        return entity instanceof NpcDisplay;
    }

    public static LivingEntity original(LivingEntity entity) {
        if (entity instanceof NpcDisplay display) {
            PlayerNpcEntity npc = display.original();
            if (npc != null) return npc;
        }
        return entity;
    }

    public static Vec3 heldFeet(PlayerNpcEntity npc, Entity passenger) {
        if (ClientBindings.IS_HELD == null || ClientBindings.HELD_FEET == null
                || !ClientBindings.query(ClientBindings.IS_HELD, passenger)) return null;
        LimbShortArms.begin(passenger);
        try {
            return (Vec3) ClientBindings.HELD_FEET.invoke(null, npc.position(), npc.getYRot(), npc.getScale(), passenger);
        } catch (ReflectiveOperationException error) {
            return null;
        } finally {
            LimbShortArms.end();
        }
    }

    private static final class ClientBindings {
        private static final boolean SUPPORTED = LimbByLimbPower.isSupported();
        private static final Field HOLDS = holds();
        private static final Method IS_HELD = bind("client.grab.GrabClient", "isHeld", Entity.class);
        private static final Method MISSING = bind("client.limb.LimbPresence", "missing", Entity.class);
        private static final Method CORPSE = bind("client.corpse.Corpses", "of", Entity.class);
        private static final Method HELD_FEET = bind("grab.GrabGeometry", "heldFeet", Vec3.class, float.class, float.class, Entity.class);

        static boolean hasScene(Entity entity) {
            try {
                return hasGrab(entity) || !missingParts(entity).isEmpty()
                        || CORPSE != null && CORPSE.invoke(null, entity) != null;
            } catch (ReflectiveOperationException error) {
                return false;
            }
        }

        static boolean hasGrab(Entity entity) {
            return isGrabbing(entity) || IS_HELD != null && query(IS_HELD, entity);
        }

        static boolean isGrabbing(Entity entity) {
            try {
                return HOLDS != null && ((Map<?, ?>) HOLDS.get(null)).containsKey(entity.getId());
            } catch (IllegalAccessException error) {
                return false;
            }
        }

        private static Field holds() {
            if (!SUPPORTED) return null;
            try {
                Field holds = Class.forName("fr.limbbylimb.client.grab.GrabClient").getDeclaredField("HOLDS");
                holds.setAccessible(true);
                return holds;
            } catch (ReflectiveOperationException | LinkageError error) {
                CheatNpc.LOGGER.warn("Could not bind Limb by Limb client scenes", error);
                return null;
            }
        }

        static boolean query(Method method, Entity entity) {
            try {
                return (boolean) method.invoke(null, entity);
            } catch (ReflectiveOperationException error) {
                return false;
            }
        }

        private static Method bind(String owner, String name, Class<?>... parameters) {
            if (!SUPPORTED) return null;
            try {
                return Class.forName("fr.limbbylimb." + owner).getMethod(name, parameters);
            } catch (ReflectiveOperationException | LinkageError error) {
                CheatNpc.LOGGER.warn("Could not bind Limb by Limb client method {}", name, error);
                return null;
            }
        }
    }

}
