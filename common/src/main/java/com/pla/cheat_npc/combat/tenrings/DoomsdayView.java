package com.pla.cheat_npc.combat.tenrings;

import com.pla.cheat_npc.CheatNpc;
import dev.architectury.networking.NetworkManager;
import dev.architectury.platform.Platform;
import io.netty.buffer.Unpooled;
import dev.architectury.utils.Env;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

final class DoomsdayView {
    private static final ResourceLocation ID = new ResourceLocation(CheatNpc.ID, "doomsday_actor");

    private DoomsdayView() {}

    static void register() {
        if (Platform.getEnvironment() == Env.CLIENT) {
            NetworkManager.registerReceiver(NetworkManager.Side.S2C, ID, (buffer, context) -> {
                int entityId = buffer.readVarInt();
                var actor = buffer.readUUID();
                context.queue(() -> DoomsdayClientView.select(entityId, actor));
            });
        }
    }

    static void select(ServerPlayer viewer, DoomsdayCaster caster, int entityId) {
        var message = new FriendlyByteBuf(Unpooled.buffer());
        message.writeVarInt(entityId);
        message.writeUUID(caster.getUUID());
        NetworkManager.sendToPlayer(viewer, ID, message);
    }
}
