package com.pla.cheat_npc.combat.tenrings.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.pla.cheat_npc.combat.NpcDisplay;
import com.pla.cheat_npc.combat.tenrings.DoomsdayClientView;
import com.pla.smart_npc.entity.PlayerNpcEntity;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;
import java.util.UUID;

@Pseudo
@Mixin(targets = "dev.tenrings.RingsClient", remap = false)
abstract class NpcWorldActorMixin {
    @Shadow @Final private static Map<UUID, ?> shows;

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void cheatNpc$trackShows(CallbackInfo ci) {
        DoomsdayClientView.bindShows(shows);
    }

    @Inject(method = "clear", at = @At("TAIL"))
    private static void cheatNpc$clearActor(CallbackInfo ci) {
        DoomsdayClientView.clear();
    }

    @ModifyExpressionValue(method = "caster", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;getEntity(I)Lnet/minecraft/world/entity/Entity;"))
    private static Entity cheatNpc$worldActor(Entity entity) {
        return entity instanceof PlayerNpcEntity npc && DoomsdayClientView.performing(npc) ? NpcDisplay.of(npc) : entity;
    }

    // Leaving an NPC film returns the viewer to free movement. The NPC keeps its pose.
    @Inject(method = "dancing", at = @At("HEAD"), cancellable = true)
    private static void cheatNpc$continueCast(@Coerce Object show, AbstractClientPlayer actor, CallbackInfoReturnable<Boolean> cir) {
        if (actor instanceof NpcDisplay) cir.setReturnValue(true);
    }
}
