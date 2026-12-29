package com.pla.cheat_npc.combat.tenrings.mixin;

import com.pla.cheat_npc.combat.tenrings.DoomsdayClientView;
import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Pseudo
@Mixin(targets = "dev.tenrings.PlayerCast", remap = false)
abstract class NativeFilmActorMixin {
    @ModifyVariable(method = "cinema", at = @At("STORE"), ordinal = 0)
    private AbstractClientPlayer cheatNpc$actor(AbstractClientPlayer player) {
        return DoomsdayClientView.actor(player);
    }
}
