package com.pla.cheat_npc.combat.limb.mixin;

import com.pla.cheat_npc.combat.NpcDisplay;
import com.pla.cheat_npc.combat.limb.LimbClientActor;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "fr.limbbylimb.client.pose.mc26.LimbPoses", remap = false)
abstract class LimbCrawlMixin {
    // NPC display players never tick. Supply the same dry-land swim state
    // Limb by Limb uses to calculate the arm strokes and torso height.
    @Inject(method = "extract", at = @At("HEAD"), require = 0)
    private static void cheatNpc$crawl(Entity actor, AvatarRenderState state, float partialTick, boolean local, CallbackInfo ci) {
        if (actor instanceof NpcDisplay display && LimbClientActor.shouldCrawl(display)) {
            state.isVisuallySwimming = true;
            state.swimAmount = 1.0F;
        }
    }
}
