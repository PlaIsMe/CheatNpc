package com.pla.cheat_npc.combat;

import com.mojang.authlib.GameProfile;
import com.pla.smart_npc.client.renderer.FakePlayerTextureUtils;
import com.pla.smart_npc.entity.PlayerNpcEntity;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.ItemStack;

import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.WeakHashMap;

/** A render-only player, never added to the client world or player list. */
public final class NpcDisplay extends RemotePlayer {
    private static final Map<PlayerNpcEntity, WeakReference<NpcDisplay>> ACTORS = new WeakHashMap<>();
    private final WeakReference<PlayerNpcEntity> original;
    private int lastTick = -1;
    private PlayerSkin skin;

    private NpcDisplay(PlayerNpcEntity npc) {
        super((ClientLevel) npc.level(), new GameProfile(npc.getUUID(), npc.getName().getString()));
        original = new WeakReference<>(npc);
        setId(npc.getId());
    }

    public static NpcDisplay of(PlayerNpcEntity npc) {
        WeakReference<NpcDisplay> cached = ACTORS.get(npc);
        NpcDisplay display = cached == null ? null : cached.get();
        if (display == null || display.original() != npc) {
            display = new NpcDisplay(npc);
            ACTORS.put(npc, new WeakReference<>(display));
        }
        display.copyFrom(npc);
        return display;
    }

    public PlayerNpcEntity original() {
        return original.get();
    }

    private void copyFrom(PlayerNpcEntity npc) {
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
        setPose(npc.getPose());
        setInvisible(npc.isInvisible());
        setHealth(npc.getHealth());
        setDeltaMovement(npc.getDeltaMovement());
        deathTime = npc.deathTime;
        if (lastTick == npc.tickCount) return;
        tickCount = npc.tickCount;
        lastTick = tickCount;
        walkAnimation.update(npc.walkAnimation.speed(), 1.0F, 1.0F);
        skin = FakePlayerTextureUtils.getPlayerSkinData(npc);
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack item = npc.getItemBySlot(slot);
            if (!ItemStack.matches(getItemBySlot(slot), item)) setItemSlot(slot, item.copy());
        }
    }

    @Override
    public PlayerSkin getSkin() {
        return skin != null ? skin : super.getSkin();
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
