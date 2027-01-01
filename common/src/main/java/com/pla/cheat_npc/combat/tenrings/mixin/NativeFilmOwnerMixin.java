package com.pla.cheat_npc.combat.tenrings.mixin;

import com.pla.cheat_npc.combat.tenrings.DoomsdayClientView;
import java.util.UUID;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "dev.tenrings.RingsClient", remap = false)
abstract class NativeFilmOwnerMixin {
    @Redirect(method = "receive", at = @At(value = "INVOKE", target = "Ljava/util/UUID;equals(Ljava/lang/Object;)Z", ordinal = 0))
    private static boolean cheatNpc$owner(UUID local, Object owner, @Coerce Object packet) {
        return owner instanceof UUID uuid && DoomsdayClientView.owns(local, uuid, packet);
    }
}
