package com.pla.cheat_npc.combat.limb;

import com.mojang.authlib.GameProfile;
import com.pla.smart_npc.entity.PlayerNpcEntity;
import io.netty.channel.ChannelFutureListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;

/** Server-only player interface for a native hold. Clients still track the real NPC. */
public final class LimbGrabber extends ServerPlayer {
    private final PlayerNpcEntity npc;

    LimbGrabber(ServerLevel level, PlayerNpcEntity npc) {
        super(level.getServer(), level, new GameProfile(npc.getUUID(), npc.getName().getString()), ClientInformation.createDefault());
        this.npc = npc;
        setId(npc.getId());
        copyNpc();
        connection = new ServerGamePacketListenerImpl(level.getServer(), new net.minecraft.network.Connection(PacketFlow.SERVERBOUND), this, CommonListenerCookie.createInitial(getGameProfile(), false)) {
            @Override
            public void send(Packet<?> packet, ChannelFutureListener listener) {
                if (packet instanceof ClientboundSetPassengersPacket passengers) level.getChunkSource().sendToTrackingPlayers(npc, passengers);
            }
        };
    }

    void copyNpc() {
        xo = getX();
        yo = getY();
        zo = getZ();
        setYRot(npc.getYRot());
        setXRot(npc.getXRot());
        setYHeadRot(npc.getYHeadRot());
        if (!isPassenger()) setPos(npc.position());
        setHealth(npc.getHealth());
        hurtTime = npc.hurtTime;
    }

    @Override
    public boolean considersEntityAsAlly(Entity other) {
        return other == npc || npc.isAlliedTo(other);
    }

    @Override
    public void rideTick() {
        Entity vehicle = getVehicle();
        if (vehicle != null) vehicle.positionRider(this);
    }
}
