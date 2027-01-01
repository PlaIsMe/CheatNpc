package com.pla.cheat_npc.combat.limb.mixin;

import com.pla.cheat_npc.combat.limb.LimbClientActor;
import com.pla.cheat_npc.combat.limb.LimbYsmPlayers;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "fr.limbbylimb.client.body.mc1.FirstPersonBody", remap = false)
abstract class LimbFirstPersonYsmMixin {
    @Inject(method = "shows", at = @At("RETURN"), cancellable = true, require = 0)
    private static void cheatNpc$allowYsmHands(Entity entity, Camera camera, CallbackInfoReturnable<Boolean> result) {
        if (entity == Minecraft.getInstance().player && camera.getEntity() == entity && !camera.isDetached() && LimbYsmPlayers.renders(entity)) {
            result.setReturnValue(entity.isAlive() && !entity.isInvisible() && LimbClientActor.isGrabbing(entity));
        }
    }

    @Inject(method = "beginFrame", at = @At("HEAD"), require = 0)
    private static void cheatNpc$resetHands(Camera camera, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        com.pla.cheat_npc.combat.limb.LimbYsmPieces.beginFrame();
    }

    @Inject(method = "heldEyes", at = @At("HEAD"), cancellable = true, require = 0)
    private static void cheatNpc$skipVanillaBodyEyeOffset(Entity entity, float partialTick, CallbackInfoReturnable<Vec3> result) {
        if (entity == Minecraft.getInstance().player && LimbYsmPlayers.renders(entity)) result.setReturnValue(null);
    }
}
