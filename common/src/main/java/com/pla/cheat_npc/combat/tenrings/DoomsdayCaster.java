package com.pla.cheat_npc.combat.tenrings;

import com.mojang.authlib.GameProfile;
import com.pla.smart_npc.entity.PlayerNpcEntity;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

/** Unregistered server player used only for Doomsday's player-based cast and protection checks. */
public final class DoomsdayCaster extends ServerPlayer {
    private final PlayerNpcEntity npc;
    private final ServerPlayer viewer;
    private final boolean automatic;
    DoomsdayCaster(PlayerNpcEntity npc, ServerLevel level, ServerPlayer viewer, boolean preview, boolean automatic) {
        super(level.getServer(), level, new GameProfile(npc.getUUID(), npc.getName().getString()), ClientInformation.createDefault());
        this.npc = npc;
        this.viewer = viewer;
        this.automatic = automatic;
        snapTo(npc.getX(), npc.getY(), npc.getZ(), npc.getYRot(), npc.getXRot());
        setShiftKeyDown(preview);
    }

    public PlayerNpcEntity npc() {
        return npc;
    }

    ServerPlayer viewer() {
        return viewer != null && viewer.isAlive() && !viewer.isRemoved() && viewer.level() == level() ? viewer : null;
    }

    @Override
    public boolean considersEntityAsAlly(Entity entity) {
        return entity == npc || npc.isAlliedTo(entity);
    }

    @Override
    public boolean canHarmPlayer(net.minecraft.world.entity.player.Player player) {
        return !automatic && super.canHarmPlayer(player);
    }

}
