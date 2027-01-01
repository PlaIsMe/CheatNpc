package com.pla.cheat_npc.combat.tenrings;

import com.pla.cheat_npc.combat.NpcDisplay;
import com.pla.smart_npc.entity.PlayerNpcEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.UUID;

/** Supplies the actor to Doomsday's own directed film. Esc and V stay in Doomsday. */
public final class DoomsdayClientView {
    private static Map<UUID, ?> shows = Map.of();

    private static ClientLevel level;
    private static int entityId;
    private static NpcDisplay display;
    private static UUID renderingActor;
    private static Selection pendingActor;

    public static void clear() {
        display = null;
        level = null;
        renderingActor = null;
        if (pendingActor != null && pendingActor.level != Minecraft.getInstance().level) pendingActor = null;
    }

    public static void bindShows(Map<UUID, ?> active) {
        shows = active;
    }

    public static boolean performing(PlayerNpcEntity npc) {
        return shows.containsKey(npc.getUUID());
    }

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
        if (!(current.getEntity(owner) instanceof PlayerNpcEntity npc)) return false;
        useActor(current, npc.getId(), owner);
        return true;
    }

    public static AbstractClientPlayer actor(AbstractClientPlayer player) {
        if (!validLevel() || renderingActor == null) return player;
        PlayerNpcEntity npc = filmNpc();
        if (npc != null) display = NpcDisplay.of(npc);
        return display != null ? display : player;
    }

    static PlayerNpcEntity filmNpc() {
        if (!validLevel() || renderingActor == null) return null;
        return trackedNpc(renderingActor);
    }

    private static PlayerNpcEntity trackedNpc(UUID owner) {
        return level.getEntity(entityId) instanceof PlayerNpcEntity npc && npc.getUUID().equals(owner) ? npc : null;
    }

    private static boolean validLevel() {
        return level != null && level == Minecraft.getInstance().level;
    }

    private record Selection(ClientLevel level, int entityId, UUID uuid, long receivedAt) {}

    private static final class NearbyFilm {
        private static final Field OWN = field("dev.tenrings.RingsClient", "own");
        private static final String SETTINGS = "dev.tenrings.Settings";
        private static final Field NEARBY = field(SETTINGS, "nearby");
        private static final Field FILM = field(SETTINGS, "film");
        private static final Method AGE = packetMethod("age");

        static boolean canOpen(Object packet) {
            if (OWN == null || NEARBY == null || FILM == null || AGE == null) return false;
            try {
                return OWN.get(null) == null && (int) AGE.invoke(packet) == 0 && NEARBY.getBoolean(null) && FILM.getBoolean(null);
            } catch (ReflectiveOperationException error) {
                return false;
            }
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
}
