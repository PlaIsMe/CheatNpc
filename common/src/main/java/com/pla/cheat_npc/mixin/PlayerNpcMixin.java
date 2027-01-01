package com.pla.cheat_npc.mixin;

import com.pla.cheat_npc.CheatNpc;
import com.pla.cheat_npc.entity.CheatNpcState;
import com.pla.cheat_npc.entity.ai.CreativeFlightAi;
import com.pla.cheat_npc.entity.goal.CreativeNpcGoal;
import com.pla.cheat_npc.entity.goal.CombatPowerGoal;
import com.pla.smart_npc.clazz.FakePlayer;
import com.pla.smart_npc.entity.PlayerNpcEntity;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.Level;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerNpcEntity.class)
abstract class PlayerNpcMixin extends FakePlayer implements CheatNpcState.Holder {
    @Unique private final CheatNpcState cheatNpc$state = new CheatNpcState();
    @Unique private CreativeNpcGoal cheatNpc$creativeGoal;

    protected PlayerNpcMixin(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    @Unique
    private PlayerNpcEntity cheatNpc$self() {
        return (PlayerNpcEntity) (Object) this;
    }

    @Override
    public CheatNpcState cheatNpcState() {
        return cheatNpc$state;
    }

    @Override
    public boolean cheatNpcAttack(PlayerNpcEntity target) {
        PlayerNpcEntity npc = cheatNpc$self();
        npc.triggerMainHandAttackAnimation();
        return level() instanceof ServerLevel level && super.doHurtTarget(level, target);
    }

    @Inject(method = "registerGoals", at = @At("TAIL"))
    private void cheatNpc$addGoal(CallbackInfo ci) {
        cheatNpc$creativeGoal = new CreativeNpcGoal(cheatNpc$self());
        goalSelector.addGoal(-10, cheatNpc$creativeGoal);
        goalSelector.addGoal(-20, new CombatPowerGoal(cheatNpc$self()));
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void cheatNpc$tick(CallbackInfo ci) {
        PlayerNpcEntity npc = cheatNpc$self();
        if (!(level() instanceof ServerLevel) || !isAlive() || !hasUsername()) return;
        cheatNpc$state.assignCreative(npc);
        CheatNpc.combat().tick(npc);
        if (cheatNpc$state.landing() && (onGround() || isInWater() || isPassenger())) cheatNpc$state.finishLanding();
    }

    @Inject(method = "travel", at = @At("HEAD"), cancellable = true)
    private void cheatNpc$fly(Vec3 input, CallbackInfo ci) {
        PlayerNpcEntity npc = cheatNpc$self();
        if (!(level() instanceof ServerLevel level) || !isAlive() || isPassenger()) return;
        if (CheatNpc.combat().locksTravel(npc)) {
            // A held mob can push the real NPC away from the stationary grab proxy.
            npc.setDeltaMovement(Vec3.ZERO);
            npc.fallDistance = 0;
            ci.cancel();
        } else if (!CheatNpc.combat().controlsMovement(npc) && !isNoAi() && cheatNpc$state.creative()) {
            CreativeFlightAi.move(npc, level);
            ci.cancel();
        }
    }

    @Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
    private void cheatNpc$protect(ServerLevel level, DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (!source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                && (cheatNpc$state.creative() || cheatNpc$state.landing() && source.is(DamageTypeTags.IS_FALL))) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "die", at = @At("HEAD"))
    private void cheatNpc$onDeath(DamageSource source, CallbackInfo ci) {
        if (level() instanceof ServerLevel) {
            if (cheatNpc$creativeGoal != null) cheatNpc$creativeGoal.stop();
            CheatNpc.combat().stop(cheatNpc$self());
        }
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void cheatNpc$save(ValueOutput tag, CallbackInfo ci) {
        cheatNpc$state.save(tag);
        if (cheatNpc$creativeGoal != null) cheatNpc$creativeGoal.saveHand(tag);
        CheatNpc.combat().saveHand(cheatNpc$self(), tag);
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void cheatNpc$load(ValueInput tag, CallbackInfo ci) {
        cheatNpc$state.load(tag);
        tag.read("CheatNpcPreviousHand", ItemStack.OPTIONAL_CODEC).ifPresent(cheatNpc$self()::setMainHandItemForAi);
    }

    @Inject(method = {"tickExplorationClimbFallback", "tickHighIdleDescentRecovery", "tickIdleResourceStuckFallback"},
            at = @At("HEAD"), cancellable = true, remap = false)
    private void cheatNpc$skipFallbacks(ServerLevel level, CallbackInfo ci) {
        if (cheatNpc$state.creative() || CheatNpc.combat().controlsMovement(cheatNpc$self())) ci.cancel();
    }
}



