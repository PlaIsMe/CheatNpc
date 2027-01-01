package com.pla.cheat_npc.combat.limb.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.pla.cheat_npc.combat.limb.LimbClientActor;
import com.pla.cheat_npc.combat.limb.LimbShortArms;
import com.pla.cheat_npc.config.PatchConfig;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.Coerce;

@Pseudo
@Mixin(targets = "fr.limbbylimb.client.grab.GrabScene", remap = false)
abstract class LimbGrabSceneMixin {
    @Coerce
    @WrapMethod(method = "compute")
    private static Object cheatNpc$poseForView(@Coerce Object hold, Player grabber, LivingEntity held, float partialTick, Operation<Object> original) {
        Boolean longArms = PatchConfig.limbByLimb() ? LimbClientActor.firstPersonGrab(grabber) : null;
        boolean npcFallback = longArms == null && LimbClientActor.isDisplay(grabber);
        Boolean previous = LimbShortArms.setView(longArms);
        if (npcFallback) LimbShortArms.begin(held == null ? null : LimbClientActor.original(held));
        try {
            return original.call(hold, grabber, held, partialTick);
        } finally {
            if (npcFallback) LimbShortArms.end();
            LimbShortArms.setView(previous);
        }
    }
}
