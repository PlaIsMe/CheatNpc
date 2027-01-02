package com.pla.cheat_npc.combat.limb;

import com.mojang.authlib.GameProfile;
import com.pla.cheat_npc.CheatNpc;
import com.pla.smart_npc.client.renderer.FakePlayerTextureUtils;
import com.pla.smart_npc.entity.PlayerNpcEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.WeakHashMap;

/** Presents the tracked NPC as a player only inside Limb by Limb's grab animation. */
public final class LimbClientActor {
    private static final Map<PlayerNpcEntity, Display> ACTORS = new WeakHashMap<>();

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
        return entity instanceof PlayerNpcEntity npc && ClientBindings.SUPPORTED ? display(npc) : entity;
    }

    public static AbstractClientPlayer posed(Entity entity) {
        return entity instanceof PlayerNpcEntity npc && hasScene(npc) ? display(npc) : null;
    }

    public static boolean hasScene(Entity entity) {
        return ClientBindings.hasScene(entity);
    }

    public static boolean isGrabbing(Entity entity) {
        return ClientBindings.isGrabbing(entity);
    }

    public static boolean isSplitting(Entity entity) {
        return ClientBindings.SPLITTING != null && ClientBindings.query(ClientBindings.SPLITTING, entity);
    }

    public static boolean splitRemains(Entity entity) {
        return ClientBindings.SPLIT_REMAINS != null && ClientBindings.query(ClientBindings.SPLIT_REMAINS, entity);
    }

    static Set<?> missingParts(Entity entity) {
        if (ClientBindings.MISSING == null) return Set.of();
        try {
            return (Set<?>) ClientBindings.MISSING.invoke(null, entity);
        } catch (ReflectiveOperationException error) {
            return Set.of();
        }
    }

    static boolean hasGrab(Entity entity) {
        return ClientBindings.hasGrab(entity);
    }

    public static boolean usesLimbPose(AbstractClientPlayer player) {
        return player != null && (isDisplay(player) || isCrawling(player));
    }

    static boolean isCrawling(AbstractClientPlayer player) {
        if (player instanceof Display display) return display.crawling;
        return player.isVisuallySwimming() && !player.isInWater() && missingBothLegs(player);
    }

    private static boolean missingBothLegs(Entity entity) {
        if (ClientBindings.LEFT_LEG == null || ClientBindings.RIGHT_LEG == null) return false;
        Set<?> missing = missingParts(entity);
        return missing.contains(ClientBindings.LEFT_LEG) && missing.contains(ClientBindings.RIGHT_LEG);
    }

    public static boolean isFirstPersonBody() {
        if (ClientBindings.CURRENT_FRAME == null || ClientBindings.FIRST_PERSON == null) return false;
        try {
            Object frame = ClientBindings.CURRENT_FRAME.invoke(null);
            return frame != null && ClientBindings.FIRST_PERSON.getBoolean(frame);
        } catch (ReflectiveOperationException error) {
            return false;
        }
    }

    public static boolean firstPersonGrab(Player grabber) {
        Minecraft mc = Minecraft.getInstance();
        return grabber == mc.player && mc.getCameraEntity() == grabber && mc.options.getCameraType().isFirstPerson();
    }

    public static boolean isDisplay(Entity entity) {
        return entity instanceof Display;
    }

    public static LivingEntity original(LivingEntity entity) {
        if (entity instanceof Display display) {
            PlayerNpcEntity npc = display.original.get();
            if (npc != null) return npc;
        }
        return entity;
    }

    private static Display display(PlayerNpcEntity npc) {
        Display display = ACTORS.computeIfAbsent(npc, Display::new);
        display.copyFrom(npc);
        return display;
    }

    public static Vec3 heldFeet(PlayerNpcEntity npc, Entity passenger) {
        if (ClientBindings.IS_HELD == null || ClientBindings.HELD_FEET == null
                || !ClientBindings.query(ClientBindings.IS_HELD, passenger)) return null;
        LimbShortArms.begin();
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
        private static final Method CURRENT_FRAME = bind("client.render.mc1.EntityFrame", "current");
        private static final Field FIRST_PERSON = field("client.render.mc1.EntityFrame", "firstPersonBody");
        private static final Object LEFT_LEG = limb("LEFT_LEG");
        private static final Object RIGHT_LEG = limb("RIGHT_LEG");
        private static final Method IS_HELD = bind("client.grab.GrabClient", "isHeld", Entity.class);
        private static final Method MISSING = bind("client.limb.LimbPresence", "missing", Entity.class);
        private static final Method CORPSE = bind("client.corpse.Corpses", "of", Entity.class);
        private static final Method SPLITTING = bind("client.grab.GrabClient", "isBeingSplit", Entity.class);
        private static final Method SPLIT_REMAINS = bind("client.gore.SplitRemains", "hides", Entity.class);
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

        private static Object limb(String name) {
            Field part = field("limb.Limb", name);
            try {
                return part == null ? null : part.get(null);
            } catch (IllegalAccessException error) {
                CheatNpc.LOGGER.warn("Could not read Limb by Limb part {}", name, error);
                return null;
            }
        }

        private static Field field(String owner, String name) {
            if (!SUPPORTED) return null;
            try {
                return Class.forName("fr.limbbylimb." + owner).getField(name);
            } catch (ReflectiveOperationException | LinkageError error) {
                CheatNpc.LOGGER.warn("Could not bind Limb by Limb field {}.{}", owner, name, error);
                return null;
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

    private static final class Display extends RemotePlayer {
        private final WeakReference<PlayerNpcEntity> original;
        private boolean crawling;
        private int lastTick = -1;
        private ResourceLocation skin;
        private String model = "default";

        Display(PlayerNpcEntity npc) {
            super((ClientLevel) npc.level(), new GameProfile(npc.getUUID(), npc.getName().getString()));
            original = new WeakReference<>(npc);
            setId(npc.getId());
        }

        void copyFrom(PlayerNpcEntity npc) {
            setPos(npc.position());
            xo = npc.xo;
            yo = npc.yo;
            zo = npc.zo;
            xOld = npc.xOld;
            yOld = npc.yOld;
            zOld = npc.zOld;
            setYRot(npc.getYRot());
            yRotO = npc.yRotO;
            setXRot(npc.getXRot());
            xRotO = npc.xRotO;
            setYHeadRot(npc.getYHeadRot());
            yHeadRotO = npc.yHeadRotO;
            yBodyRot = npc.yBodyRot;
            yBodyRotO = npc.yBodyRotO;
            crawling = npc.isAlive() && !npc.isPassenger() && !npc.isInWater() && !npc.isSleeping()
                    && !npc.isFallFlying() && missingBothLegs(npc) && !hasGrab(npc);
            setPose(crawling ? Pose.SWIMMING : npc.getPose());
            setInvisible(npc.isInvisible());
            setHealth(npc.getHealth());
            setDeltaMovement(npc.getDeltaMovement());
            deathTime = npc.deathTime;
            if (lastTick == npc.tickCount) return;
            tickCount = npc.tickCount;
            lastTick = tickCount;
            walkAnimation.update(npc.walkAnimation.speed(), 1.0F);
            skin = FakePlayerTextureUtils.getPlayerSkin(npc);
            model = FakePlayerTextureUtils.getPlayerSkinType(npc.getProfile()) == FakePlayerTextureUtils.SkinType.SLIM ? "slim" : "default";
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                ItemStack item = npc.getItemBySlot(slot);
                if (!ItemStack.matches(getItemBySlot(slot), item)) setItemSlot(slot, item.copy());
            }
        }

        @Override
        public PlayerSkin getSkin() {
            if (skin == null) return super.getSkin();
            PlayerSkin.Model shape = "slim".equals(model) ? PlayerSkin.Model.SLIM : PlayerSkin.Model.WIDE;
            return new PlayerSkin(skin, null, null, null, shape, false);
        }

        @Override
        public float getSwimAmount(float partialTick) {
            // This render-only player never ticks vanilla's swim interpolation.
            return crawling ? 1.0F : super.getSwimAmount(partialTick);
        }

        @Override
        public boolean isSpectator() {
            return false;
        }

        @Override
        public boolean isModelPartShown(PlayerModelPart part) {
            return true;
        }
    }
}

