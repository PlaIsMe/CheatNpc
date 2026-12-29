package com.pla.cheat_npc.combat.tenrings.mixin;

import com.pla.smart_npc.client.compat.YesSteveModelClientCompat;
import com.pla.smart_npc.client.renderer.FakePlayerRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = FakePlayerRenderer.class, remap = false)
public interface NpcYsmRendererAccess {
    @Accessor("yesSteveModel")
    YesSteveModelClientCompat cheatNpc$ysm();
}
