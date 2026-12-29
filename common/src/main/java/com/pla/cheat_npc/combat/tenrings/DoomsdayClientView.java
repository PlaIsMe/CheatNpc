package com.pla.cheat_npc.combat.tenrings;

import com.mojang.authlib.GameProfile;
import com.pla.smart_npc.client.renderer.FakePlayerTextureUtils;
import com.pla.smart_npc.entity.PlayerNpcEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.ItemStack;

import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/** Supplies the actor to Doomsday's own directed film. Esc and V stay in Doomsday. */
public final class DoomsdayClientView {
    private static ClientLevel level;
    private static final Map<PlayerNpcEntity, WeakReference<Display>> WORLD_ACTORS = new WeakHashMap<>();
    private static UUID actorId;
    private static int entityId;
    private static long receivedAt;
    private static Display display;
    private static UUID renderingActor;
    private static UUID pendingActor;

    private DoomsdayClientView() {}

    static void select(int id, UUID uuid) {
        level = Minecraft.getInstance().level;
        actorId = uuid;
        pendingActor = uuid;
        entityId = id;
        receivedAt = level == null ? 0 : level.getGameTime();
        display = null;
    }

    public static boolean owns(UUID local, UUID owner) {
        if (local.equals(owner)) {
            renderingActor = null;
            return true;
        }
        if (owner.equals(pendingActor) && validLevel() && level.getGameTime() - receivedAt < 100L) {
            renderingActor = owner;
            pendingActor = null;
            return true;
        }
        return false;
    }

    public static AbstractClientPlayer actor(AbstractClientPlayer player) {
        if (!validLevel() || renderingActor == null || !renderingActor.equals(actorId)) return player;
        PlayerNpcEntity npc = filmNpc();
        if (npc != null) return display(npc);
        return display;
    }

    static PlayerNpcEntity filmNpc() {
        if (!validLevel() || renderingActor == null || !renderingActor.equals(actorId)) return null;
        return level.getEntity(entityId) instanceof PlayerNpcEntity npc && npc.getUUID().equals(renderingActor) ? npc : null;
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
