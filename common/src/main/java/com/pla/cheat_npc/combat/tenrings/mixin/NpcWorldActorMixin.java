package com.pla.cheat_npc.combat.tenrings.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.pla.cheat_npc.combat.tenrings.DoomsdayActorRender;
import com.pla.smart_npc.clazz.FakePlayer;
import com.pla.smart_npc.client.renderer.FakePlayerRenderer;
import com.pla.smart_npc.entity.PlayerNpcEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = FakePlayerRenderer.class, remap = false)
abstract class NpcWorldActorMixin extends HumanoidMobRenderer<FakePlayer, PlayerModel<FakePlayer>> {
    protected NpcWorldActorMixin(EntityRendererProvider.Context context, PlayerModel<FakePlayer> model, float radius) {
        super(context, model, radius);
    }

    @Shadow protected abstract boolean shouldShowName(FakePlayer player);

    @Inject(method = {
            "render(Lcom/pla/smart_npc/clazz/FakePlayer;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            "render(Lcom/pla/smart_npc/clazz/FakePlayer;FFLnet/minecraft/class_4587;Lnet/minecraft/class_4597;I)V"
    }, at = @At("HEAD"), cancellable = true)
    private void cheatNpc$worldActor(FakePlayer player, float yaw, float partial, PoseStack poses, MultiBufferSource buffers, int light, CallbackInfo ci) {
        if (!(player instanceof PlayerNpcEntity npc)) return;
        var access = (NpcYsmRendererAccess) this;
        if (DoomsdayActorRender.world(npc, access.cheatNpc$ysm(), poses, buffers, light, partial)) {
            if (shouldShowName(player)) renderNameTag(player, player.getDisplayName(), poses, buffers, light);
            ci.cancel();
        }
    }
}
