package com.pla.cheat_npc.combat.tenrings.mixin;

import com.pla.cheat_npc.combat.tenrings.DoomsdayFilmActor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "dev.tenrings.Stage", remap = false)
abstract class NativeStageActorMixin {
    @Inject(method = "draw(FIILdev/tenrings/Orbit$Camera;IIF)V", at = @At("HEAD"))
    private void cheatNpc$prepareYsmActor(float frame, int width, int height, @Coerce Object camera,
                                          int scene, int depth, float opacity, CallbackInfo ci) {
        if (camera == null) DoomsdayFilmActor.prepare(frame, width, height);
    }

    @Inject(method = "actorPass", at = @At("HEAD"), cancellable = true)
    private void cheatNpc$drawYsmActor(float frame, @Coerce Object camera, CallbackInfo ci) {
        if (DoomsdayFilmActor.drawPrepared(frame)) ci.cancel();
    }

    @ModifyArg(method = "shader", at = @At(value = "INVOKE",
            target = "Lorg/lwjgl/opengl/GL32C;glShaderSource(ILjava/lang/CharSequence;)V"), index = 1)
    private static CharSequence cheatNpc$finiteActorLighting(CharSequence shader) {
        String source = shader.toString();
        if (!source.contains("uniform sampler2D skinMap;")) return shader;
        // Discard undefined HDR fragments before Doomsday's mipmapped bloom expands them.
        return source.replace("pow(1.-abs(dot(n,normalize(eye-pos))),2.)", "pow(max(0.,1.-abs(dot(n,normalize(eye-pos)))),2.)")
                .replace("color=vec4(c,1.-smoothstep", "if(any(isnan(c))||any(isinf(c))) discard;\n    color=vec4(c,1.-smoothstep");
    }
}
