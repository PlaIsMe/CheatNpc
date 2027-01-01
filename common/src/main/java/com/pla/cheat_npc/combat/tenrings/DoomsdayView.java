package com.pla.cheat_npc.combat.tenrings;

import com.pla.cheat_npc.CheatNpc;
import dev.architectury.networking.NetworkManager;
import dev.architectury.platform.Platform;
import dev.architectury.utils.Env;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

record DoomsdayView(int entityId, UUID actor) implements CustomPacketPayload {
    private static final Type<DoomsdayView> TYPE = new Type<>(Identifier.fromNamespaceAndPath(CheatNpc.ID, "doomsday_actor"));
    private static final StreamCodec<FriendlyByteBuf, DoomsdayView> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, DoomsdayView::entityId, UUIDUtil.STREAM_CODEC, DoomsdayView::actor, DoomsdayView::new);

    @Override
    public Type<DoomsdayView> type() {
        return TYPE;
    }

    static void register() {
        if (Platform.getEnvironment() != Env.CLIENT) {
            NetworkManager.registerS2CPayloadType(TYPE, CODEC);
            return;
        }
        NetworkManager.registerS2C(TYPE, CODEC, (message, context) ->
                context.queue(() -> DoomsdayClientView.select(message.entityId, message.actor)));
    }

    static void select(ServerPlayer viewer, DoomsdayCaster caster, int entityId) {
        NetworkManager.sendToPlayer(viewer, new DoomsdayView(entityId, caster.getUUID()));
    }
}
