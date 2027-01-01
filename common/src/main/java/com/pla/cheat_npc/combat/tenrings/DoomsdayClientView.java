package com.pla.cheat_npc.combat.tenrings;

import com.mojang.authlib.GameProfile;
import com.pla.smart_npc.client.renderer.FakePlayerTextureUtils;
import com.pla.smart_npc.entity.PlayerNpcEntity;
import dev.architectury.platform.Platform;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.ItemStack;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/** Supplies the actor to Doomsday's own directed film. Esc and V stay in Doomsday. */
public final class DoomsdayClientView {
    private static ClientLevel level;
    private static final Map<PlayerNpcEntity, WeakReference<Display>> WORLD_ACTORS = new WeakHashMap<>();
    private static int entityId;
    private static Display display;
    private static UUID renderingActor;
    private static Selection pendingActor;

    private DoomsdayClientView() {}

    static void select(int id, UUID uuid) {
        ClientLevel current = Minecraft.getInstance().level;
        pendingActor = current == null ? null : new Selection(current, id, uuid, current.getGameTime());
    }

    private static void useActor(ClientLevel current, int id, UUID uuid) {
        level = current;
        entityId = id;
        renderingActor = uuid;
        display = null;
    }

    public static boolean owns(UUID local, UUID owner, Object packet) {
        if (local.equals(owner)) {
            renderingActor = null;
            return true;
        }
        ClientLevel current = Minecraft.getInstance().level;
        if (current == null) return false;
        Selection pending = pendingActor;
        if (pending != null && (pending.level != current || current.getGameTime() - pending.receivedAt >= 100L)) {
            pendingActor = null;
            pending = null;
        }
        if (pending != null && owner.equals(pending.uuid)) {
            pendingActor = null;
            useActor(current, pending.entityId, owner);
            return true;
        }
        if (!NearbyFilm.canOpen(packet)) return false;
        // Native packets already use Ten Rings' nearby radius and carry the NPC's entity UUID.
        for (var entity : current.entitiesForRendering()) {
            if (entity instanceof PlayerNpcEntity npc && owner.equals(npc.getUUID())) {
                useActor(current, npc.getId(), owner);
                return true;
            }
        }
        return false;
    }

    public static AbstractClientPlayer actor(AbstractClientPlayer player) {
        if (!validLevel() || renderingActor == null) return player;
        PlayerNpcEntity npc = filmNpc();
        if (npc != null) return display(npc);
        return display != null ? display : player;
    }

    static PlayerNpcEntity filmNpc() {
        if (!validLevel() || renderingActor == null) return null;
        return trackedNpc(renderingActor);
    }

    private static PlayerNpcEntity trackedNpc(UUID owner) {
        return level.getEntity(entityId) instanceof PlayerNpcEntity npc && npc.getUUID().equals(owner) ? npc : null;
    }

    static AbstractClientPlayer display(PlayerNpcEntity npc) {
        Display player;
        if (npc.getUUID().equals(renderingActor)) {
            if (display == null) display = new Display(npc);
            player = display;
        } else {
            WeakReference<Display> previous = WORLD_ACTORS.get(npc);
            player = previous == null ? null : previous.get();
            if (player == null) {
                player = new Display(npc);
                WORLD_ACTORS.put(npc, new WeakReference<>(player));
            }
        }
        player.copyFrom(npc);
        return player;
    }

    private static boolean validLevel() {
        return level != null && level == Minecraft.getInstance().level;
    }

    private record Selection(ClientLevel level, int entityId, UUID uuid, long receivedAt) {}

    private static final class NearbyFilm {
        private static final Field OWN = field("dev.tenrings.RingsClient", "own");
        private static final String SETTINGS = Platform.isFabric() ? "dev.tenrings.Settings" : "dev.tenrings.TenRings";
        private static final Field NEARBY = field(SETTINGS, Platform.isFabric() ? "nearby" : "SHOW_NEARBY");
        private static final Field FILM = field(SETTINGS, Platform.isFabric() ? "film" : "SHOW_FILM");
        private static final Method AGE = packetMethod("age");

        static boolean canOpen(Object packet) {
            if (OWN == null || NEARBY == null || FILM == null || AGE == null) return false;
            try {
                return OWN.get(null) == null && (int) AGE.invoke(packet) == 0 && value(NEARBY) && value(FILM);
            } catch (ReflectiveOperationException error) {
                return false;
            }
        }

        private static boolean value(Field field) throws ReflectiveOperationException {
            Object setting = field.get(null);
            if (setting instanceof Boolean enabled) return enabled;
            return Boolean.TRUE.equals(setting.getClass().getMethod("get").invoke(setting));
        }

        private static Field field(String owner, String name) {
            try {
                Field field = Class.forName(owner).getDeclaredField(name);
                field.setAccessible(true);
                return field;
            } catch (ReflectiveOperationException | LinkageError error) {
                return null;
            }
        }

        private static Method packetMethod(String name) {
            try {
                Method method = Class.forName("dev.tenrings.TenRings$Cast").getDeclaredMethod(name);
                method.setAccessible(true);
                return method;
            } catch (ReflectiveOperationException | LinkageError error) {
                return null;
            }
        }
    }

    /** Detached visual actor for native player rendering on Smart NPC 1.0.10 and later. */
    private static final class Display extends RemotePlayer {
        private int lastTick = -1;
        private ResourceLocation skin;
        private String model = "default";

        Display(PlayerNpcEntity npc) {
            super((ClientLevel) npc.level(), new GameProfile(npc.getUUID(), npc.getName().getString()));
        }

        void copyFrom(PlayerNpcEntity npc) {
            setPos(npc.getX(), npc.getY(), npc.getZ());
            setYRot(npc.getYRot());
            setXRot(npc.getXRot());
            yBodyRotO = npc.yBodyRotO;
            yBodyRot = npc.yBodyRot;
            setPose(npc.getPose());
            setInvisible(npc.isInvisible());
            setHealth(npc.getHealth());
            deathTime = npc.deathTime;

            if (lastTick == npc.tickCount) return;
            lastTick = npc.tickCount;
            walkAnimation.update(npc.walkAnimation.speed(), 1.0f);
            skin = FakePlayerTextureUtils.getPlayerSkin(npc);
            model = FakePlayerTextureUtils.getPlayerSkinType(npc.getProfile()) == FakePlayerTextureUtils.SkinType.SLIM ? "slim" : "default";
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                ItemStack item = npc.getItemBySlot(slot);
                if (!ItemStack.matches(getItemBySlot(slot), item)) setItemSlot(slot, item.copy());
            }
        }

        @Override
        public ResourceLocation getSkinTextureLocation() {
            return skin == null ? super.getSkinTextureLocation() : skin;
        }

        @Override
        public String getModelName() {
            return model;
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
