package com.pla.cheat_npc.entity.goal;

import com.pla.cheat_npc.CheatNpc;
import com.pla.cheat_npc.entity.CheatNpcState;
import com.pla.cheat_npc.entity.ai.CreativeFlightAi;
import com.pla.cheat_npc.entity.ai.CreativeItemsAi;
import com.pla.smart_npc.entity.PlayerNpcEntity;
import com.pla.smart_npc.entity.ai.FarmAi;
import com.pla.smart_npc.entity.ai.PlacingBlockAi;
import com.pla.smart_npc.util.PlayerNpcHomeUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.List;

public final class CreativeNpcGoal extends Goal {
    private final PlayerNpcEntity npc;
    private final PlacingBlockAi placing;
    private PlayerNpcEntity attackTarget;
    private ItemStack weapon = ItemStack.EMPTY;
    private ItemStack previousHand = ItemStack.EMPTY;
    private Vec3 destination;
    private double flightHeight;
    private int nextDecision;
    private int attackDeadline;

    public CreativeNpcGoal(PlayerNpcEntity npc) {
        this.npc = npc;
        placing = new PlacingBlockAi(npc);
        setFlags(EnumSet.allOf(Flag.class));
    }

    @Override
    public boolean canUse() {
        return npc.level() instanceof ServerLevel && npc.isAlive() && CheatNpcState.of(npc).creative()
                && !npc.isNoAi() && !npc.isPassenger() && !CheatNpc.combat().controlsMovement(npc);
    }

    @Override
    public void start() {
        npc.getNavigation().stop();
        npc.setTarget(null);
        if (npc.isSleeping()) npc.stopSleeping();
        destination = npc.position();
        flightHeight = npc.getY();
        nextDecision = npc.tickCount + 10 + npc.getRandom().nextInt(20);
        npc.setCurrentAiState("ai.cheat_npc.creative");
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (!(npc.level() instanceof ServerLevel level) || !canUse()) return;
        if (attackTarget != null) tickAttack();
        if (npc.tickCount >= nextDecision) {
            nextDecision = npc.tickCount + npc.getRandom().nextIntBetweenInclusive(40, 90);
            if (attackTarget == null) chooseAction(level);
        }
        if (attackTarget == null && (npc.horizontalCollision || npc.verticalCollision && !npc.onGround())) {
            destination = npc.position();
        }
        Vec3 offset = destination.subtract(npc.position());
        Vec3 motion = offset.lengthSqr() > 0.09 ? offset.normalize().scale(Math.min(0.28, offset.length() * 0.35)) : Vec3.ZERO;
        if (attackTarget == null && motion.horizontalDistanceSqr() > 0.001) {
            lookAt(npc.position().add(motion.x * 5.0, npc.getEyeHeight() + motion.y * 2.0, motion.z * 5.0));
        }
        npc.setDeltaMovement(motion);
    }

    private void chooseAction(ServerLevel level) {
        if (destination.distanceToSqr(npc.position()) < 2.0) destination = CreativeFlightAi.waypoint(npc, level, flightHeight);
        switch (npc.getRandom().nextInt(5)) {
            case 0 -> {
                PlayerNpcEntity other = nearbyNpc(level);
                if (other != null) throwGift(level, other);
            }
            case 1 -> {
                attackTarget = nearbyNpc(level);
                if (attackTarget != null) {
                    previousHand = npc.getMainHandItem();
                    npc.setMainHandItemForAi(CreativeItemsAi.weapon(npc));
                    weapon = npc.getMainHandItem();
                    attackDeadline = npc.tickCount + 45;
                }
            }
            case 2 -> CreativeItemsAi.changeArmor(npc);
            case 3 -> placeBlock(level);
            default -> destination = CreativeFlightAi.waypoint(npc, level, flightHeight);
        }
    }

    private PlayerNpcEntity nearbyNpc(ServerLevel level) {
        List<PlayerNpcEntity> candidates = level.getEntitiesOfClass(PlayerNpcEntity.class, npc.getBoundingBox().inflate(9.0),
                other -> other != npc && other.isAlive() && !npc.isTeamAlliedWith(other) && npc.hasLineOfSight(other));
        return candidates.isEmpty() ? null : candidates.get(npc.getRandom().nextInt(candidates.size()));
    }

    private void tickAttack() {
        if (!attackTarget.isAlive() || attackTarget.level() != npc.level() || npc.isTeamAlliedWith(attackTarget)
                || npc.tickCount >= attackDeadline || npc.getMainHandItem() != weapon) {
            finishAttack();
            return;
        }
        lookAt(attackTarget.getEyePosition());
        Vec3 away = npc.position().subtract(attackTarget.position()).normalize();
        destination = attackTarget.position().add(away.scale(1.8)).add(0.0, 0.25, 0.0);
        if (npc.tickCount >= attackDeadline - 39 && npc.distanceToSqr(attackTarget) <= 8.0 && npc.hasLineOfSight(attackTarget)) {
            if (((CheatNpcState.Holder) npc).cheatNpcAttack(attackTarget)) {
                CheatNpc.LOGGER.debug("{} hit {} with creative weapon {}", npc.getName().getString(),
                        attackTarget.getName().getString(), BuiltInRegistries.ITEM.getKey(weapon.getItem()));
            }
            finishAttack();
        }
    }

    private void throwGift(ServerLevel level, PlayerNpcEntity other) {
        Vec3 origin = npc.getEyePosition().add(0.0, -0.3, 0.0);
        ItemEntity gift = new ItemEntity(level, origin.x, origin.y, origin.z, CreativeItemsAi.gift(npc));
        Vec3 aim = other.position().add(0.0, 0.6, 0.0).subtract(origin);
        gift.setDeltaMovement(aim.normalize().scale(0.62).add(0.0, Math.min(0.32, aim.length() * 0.037), 0.0));
        gift.setDefaultPickUpDelay();
        if (level.addFreshEntity(gift)) {
            npc.triggerMainHandUseAnimation();
            CheatNpc.LOGGER.debug("{} tossed {} toward {}", npc.getName().getString(),
                    BuiltInRegistries.ITEM.getKey(gift.getItem().getItem()), other.getName().getString());
        }
    }

    private void placeBlock(ServerLevel level) {
        if (!level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) return;
        ItemStack item = CreativeItemsAi.block(npc);
        BlockState state = ((BlockItem) item.getItem()).getBlock().defaultBlockState();
        for (int i = 0; i < 8; i++) {
            BlockPos pos = npc.blockPosition().offset(npc.getRandom().nextIntBetweenInclusive(-3, 3), -i / 3,
                    npc.getRandom().nextIntBetweenInclusive(-3, 3));
            if (!CreativeFlightAi.loaded(level, new AABB(pos).inflate(1.0))
                    || !level.isEmptyBlock(pos) || !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)
                    || PlayerNpcHomeUtil.isInsideBuildFootprint(npc, pos) || FarmAi.isInsideOwnedFarmWorkOrEntranceFootprint(npc, pos)
                    || !state.isCollisionShapeFullBlock(level, pos) || !state.canSurvive(level, pos)
                    || !placing.canPlaceWithoutClipping(level, pos, state)) continue;
            lookAt(Vec3.atCenterOf(pos));
            if (placing.placeBlock(level, pos, state)) {
                CheatNpc.LOGGER.debug("{} placed creative block {} at {}", npc.getName().getString(),
                        BuiltInRegistries.BLOCK.getKey(state.getBlock()), pos);
            }
            return;
        }
    }

    private void lookAt(Vec3 point) {
        npc.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, point);
        npc.setYBodyRot(npc.getYHeadRot());
    }

    public void saveHand(CompoundTag tag) {
        if (attackTarget != null && npc.getMainHandItem() == weapon) {
            var hands = tag.getList("HandItems", Tag.TAG_COMPOUND);
            if (!hands.isEmpty()) hands.set(0, previousHand.saveOptional(npc.registryAccess()));
        }
    }

    private void finishAttack() {
        if (npc.getMainHandItem() == weapon) npc.setMainHandItemForAi(previousHand);
        weapon = ItemStack.EMPTY;
        previousHand = ItemStack.EMPTY;
        attackTarget = null;
    }

    @Override
    public void stop() {
        if (attackTarget != null) finishAttack();
        npc.fallDistance = 0.0F;
    }
}


