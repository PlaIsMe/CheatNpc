package com.pla.cheat_npc.combat.tenrings;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.pla.cheat_npc.CheatNpc;
import com.pla.cheat_npc.combat.CombatPower;
import com.pla.cheat_npc.command.CheatCommands;
import com.pla.cheat_npc.entity.CheatNpcState;
import com.pla.smart_npc.clazz.PlayerNpcInterest;
import com.pla.smart_npc.entity.PlayerNpcEntity;
import dev.architectury.platform.Platform;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

public final class DoomsdayPower implements CombatPower {
    private static final ResourceLocation RINGS = new ResourceLocation("tenrings", "ten_rings");
    private static final int IMPACT_DISTANCE = 110;
    private static final int PRESSURE_TICK = 332;
    private static final int IMPACT_TICK = 512;
    private static final int FILM_TICKS = 685;
    private static final int COOLDOWN_TICKS = 5 * 60 * 20;
    private static final int EQUIP_TICKS = 8;

    private final DoomsdayNative nativeCast;
    private final Map<PlayerNpcEntity, ActiveCast> active = new IdentityHashMap<>();
    private final Map<PlayerNpcEntity, Windup> windups = new IdentityHashMap<>();
    private final Map<PlayerNpcEntity, ActiveCast> terrainWork = new IdentityHashMap<>();
    private final Map<UUID, ActiveCast> viewers = new HashMap<>();
    private final Map<PlayerNpcEntity, Long> nextAttempt = new WeakHashMap<>();

    private DoomsdayPower(DoomsdayNative nativeCast) {
        this.nativeCast = nativeCast;
    }

    public static CombatPower load() {
        if (!Platform.isModLoaded("tenrings")) return CombatPower.NONE;
        String version = Platform.getMod("tenrings").getVersion();
        if (!version.equals("0.18.0")) {
            CheatNpc.LOGGER.info("Cheat NPC's Ten Rings integration targets Ten Rings - Doomsday 0.18.0. Found {}.", version);
            return CombatPower.NONE;
        }
        try {
            DoomsdayNative nativeCast = new DoomsdayNative();
            DoomsdayView.register();
            return new DoomsdayPower(nativeCast);
        } catch (ReflectiveOperationException | LinkageError error) {
            CheatNpc.LOGGER.warn("Could not load the Ten Rings - Doomsday cast API", error);
            return CombatPower.NONE;
        }
    }

    @Override
    public void addCommands(LiteralArgumentBuilder<CommandSourceStack> cheat) {
        cheat.then(Commands.literal("ten_ring").then(CheatCommands.npcArgument()
                .executes(context -> force(context, false))
                .then(Commands.literal("cast").executes(context -> force(context, false)))
                .then(Commands.literal("preview").executes(context -> force(context, true)))));
    }

    @Override
    public void tick(PlayerNpcEntity npc) {
        Windup windup = windups.get(npc);
        if (windup != null) {
            tickWindup(npc, windup);
            return;
        }
        ActiveCast terrain = terrainWork.get(npc);
        if (terrain != null) {
            if (nativeCast.hasTerrainWork(terrain.nativeCast)) return;
            terrainWork.remove(npc);
            terrain.proxy.discard();
        }
        ActiveCast cast = active.get(npc);
        if (cast != null) {
            if (!eligible(npc, cast.level)) {
                finish(npc, cast, true);
                return;
            }
            int age = nativeCast.age(cast.nativeCast);
            if (age >= FILM_TICKS) {
                finish(npc, cast, false);
                return;
            }
            if (age == PRESSURE_TICK || age == IMPACT_TICK) nativeCast.impact(cast.proxy, cast.id);
            npc.setDeltaMovement(Vec3.ZERO);
            return;
        }

        if (!(npc.level() instanceof ServerLevel level) || npc.hasInterest(PlayerNpcInterest.CAUTIOUS)) return;
        CheatNpcState state = CheatNpcState.of(npc);
        state.assignRings(npc);
        if (state.ringGrantPending() && npc.tickCount % 20 == 0 && ensureRing(npc)) state.finishRingGrant();
        if (CheatNpc.combat().controlsMovement(npc)) return;
        long now = level.getGameTime();
        var target = npc.getTarget();
        if (target == null || !target.isAlive() || npc.isAlliedTo(target) || !state.ringCastReady(now) || !eligible(npc, level)) return;
        if (now < nextAttempt.getOrDefault(npc, 0L)) return;
        nextAttempt.put(npc, now + 20);
        Item item = BuiltInRegistries.ITEM.getOptional(RINGS).orElse(null);
        if (item == null || !hasRing(npc, item)) return;
        Vec3 offset = target.position().subtract(npc.position());
        double horizontal = offset.horizontalDistanceSqr();
        if (horizontal > 160 * 160 || Math.abs(offset.y) > 24 || !npc.hasLineOfSight(target)) return;
        npc.lookAt(EntityAnchorArgument.Anchor.EYES, target.getEyePosition());
        if (hasImpactChunk(npc, level)) {
            prepare(npc, level, null, false, true);
        }
    }

    @Override
    public boolean controlsMovement(PlayerNpcEntity npc) {
        return npc.level() instanceof ServerLevel && (active.containsKey(npc) || windups.containsKey(npc));
    }

    @Override
    public void stop(PlayerNpcEntity npc) {
        Windup windup = windups.remove(npc);
        if (windup != null && windup.hand != null) windup.hand.restore(npc);
        ActiveCast cast = active.get(npc);
        if (cast != null) finish(npc, cast, true);
        ActiveCast terrain = terrainWork.remove(npc);
        if (terrain != null) {
            nativeCast.stopTerrainWork(terrain.nativeCast);
            terrain.proxy.discard();
        }
        nextAttempt.remove(npc);
    }

    @Override
    public void saveHand(PlayerNpcEntity npc, CompoundTag tag) {
        ActiveCast cast = active.get(npc);
        Windup windup = windups.get(npc);
        CastHand hand = cast != null ? cast.hand : windup == null ? null : windup.hand;
        if (hand == null || npc.getMainHandItem() != hand.displayed) return;
        var hands = tag.getList("HandItems", Tag.TAG_COMPOUND);
        if (!hands.isEmpty()) hands.set(0, hand.previous.save(new CompoundTag()));
    }

    private int force(CommandContext<CommandSourceStack> context, boolean preview) {
        PlayerNpcEntity npc = CheatCommands.findNpc(context);
        if (npc == null || !(npc.level() instanceof ServerLevel level)) return 0;
        if (controlsMovement(npc) || terrainWork.containsKey(npc)) {
            return failure(context, npc.getName().getString() + " is already casting Ten Rings.");
        }
        if (CheatNpc.combat().controlsMovement(npc)) return failure(context, "This Smart NPC is busy with another cheat ability.");
        if (!eligible(npc, level)) return failure(context, "This Smart NPC cannot cast right now.");
        if (!preview && npc.hasInterest(PlayerNpcInterest.CAUTIOUS)) return failure(context, "Cautious Smart NPCs can only preview Ten Rings.");
        if (!preview && !hasImpactChunk(npc, level)) return failure(context, "Load the area 110 blocks in front of the NPC or use preview.");
        ServerPlayer viewer = context.getSource().getEntity() instanceof ServerPlayer player && player.level() == level
                && player.distanceToSqr(npc) <= 64 * 64 ? player : null;
        if (preview && viewer == null) return failure(context, "Run preview as a player within 64 blocks of the NPC.");
        if (viewer != null && (viewers.containsKey(viewer.getUUID()) || nativeCast.hasPlayerCast(viewer.getUUID())
                || windups.values().stream().anyMatch(windup -> windup.viewer == viewer))) {
            return failure(context, "Finish the current Ten Rings cast before starting another.");
        }
        if (!preview) {
            if (!ensureRing(npc)) return failure(context, "This NPC needs a free inventory slot for the Ten Rings.");
            CheatNpcState.of(npc).finishRingGrant();
        }
        prepare(npc, level, viewer, preview, false);
        context.getSource().sendSuccess(() -> Component.literal(npc.getName().getString()
                + (preview ? " is previewing Ten Rings - Doomsday." : " is casting Ten Rings - Doomsday.")), true);
        return 1;
    }

    private void prepare(PlayerNpcEntity npc, ServerLevel level, ServerPlayer viewer, boolean preview, boolean automatic) {
        windups.put(npc, new Windup(level, viewer, preview, automatic, npc.getYRot(), npc.getXRot()));
        npc.getNavigation().stop();
        npc.setDeltaMovement(Vec3.ZERO);
        npc.setCurrentAiState("ai.cheat_npc.ten_rings");
    }

    private void tickWindup(PlayerNpcEntity npc, Windup windup) {
        if (!eligible(npc, windup.level) || windup.preview && (windup.viewer == null || windup.viewer.isRemoved()
                || windup.viewer.level() != windup.level)) {
            windups.remove(npc);
            if (windup.hand != null) windup.hand.restore(npc);
            return;
        }
        npc.setDeltaMovement(Vec3.ZERO);
        npc.setYRot(windup.yaw);
        npc.setYHeadRot(windup.yaw);
        npc.setYBodyRot(windup.yaw);
        npc.setXRot(windup.pitch);
        if (windup.hand == null) {
            Item item = BuiltInRegistries.ITEM.getOptional(RINGS).orElse(null);
            if (item == null || !windup.preview && !hasRing(npc, item)) {
                windups.remove(npc);
                return;
            }
            windup.hand = new CastHand(npc, item);
            windup.startAt = windup.level.getGameTime() + EQUIP_TICKS;
            return;
        }
        if (windup.level.getGameTime() < windup.startAt) return;
        windups.remove(npc);
        if (npc.getMainHandItem() != windup.hand.displayed || !windup.preview && !hasImpactChunk(npc, windup.level)) {
            windup.hand.restore(npc);
            return;
        }
        start(npc, windup);
    }

    private void start(PlayerNpcEntity npc, Windup windup) {
        ServerLevel level = windup.level;
        ServerPlayer viewer = windup.viewer;
        boolean preview = windup.preview;
        boolean automatic = windup.automatic;
        CastHand hand = windup.hand;
        hand.hide(npc);
        DoomsdayCaster proxy = new DoomsdayCaster(npc, level, viewer, preview, automatic);
        if (viewer != null) DoomsdayView.select(viewer, proxy, npc.getId());
        Object state;
        try {
            state = nativeCast.start(proxy);
        } catch (RuntimeException failure) {
            hand.restore(npc);
            proxy.discard();
            CheatNpc.LOGGER.warn("Could not start Ten Rings for {}", npc.getName().getString(), failure);
            return;
        }
        if (state == null) {
            hand.restore(npc);
            proxy.discard();
            return;
        }
        ActiveCast cast = new ActiveCast(npc, level, proxy, state, nativeCast.id(state), viewer == null ? null : viewer.getUUID(), preview, hand);
        active.put(npc, cast);
        if (cast.viewer != null) viewers.put(cast.viewer, cast);
        npc.getNavigation().stop();
        npc.setDeltaMovement(Vec3.ZERO);
        npc.triggerMainHandUseAnimation();
        npc.setCurrentAiState("ai.cheat_npc.ten_rings");
        CheatNpc.LOGGER.debug("Started Doomsday for {} (preview={}, automatic={}, YSM={})",
                npc.getName().getString(), preview, automatic, npc.isYsmActive());
    }

    private void finish(PlayerNpcEntity npc, ActiveCast cast, boolean interrupted) {
        active.remove(npc, cast);
        cast.hand.restore(npc);
        if (cast.viewer != null) viewers.remove(cast.viewer, cast);
        int age = nativeCast.age(cast.nativeCast);
        nativeCast.end(cast.nativeCast, interrupted);
        if (!cast.preview) CheatNpcState.of(npc).deferRingCast(cast.level.getGameTime() + COOLDOWN_TICKS);
        if (!interrupted && nativeCast.hasTerrainWork(cast.nativeCast)) {
            terrainWork.put(npc, cast);
        } else {
            cast.proxy.discard();
        }
        npc.setDeltaMovement(Vec3.ZERO);
        CheatNpc.LOGGER.debug("Stopped Doomsday for {} (age={}, interrupted={})", npc.getName().getString(), age, interrupted);
    }

    public static void forward(DoomsdayCaster caster, Object packet) {
        ServerPlayer viewer = caster.viewer();
        if (CheatNpc.doomsday() instanceof DoomsdayPower power && viewer != null) {
            power.nativeCast.send(viewer, packet);
        }
    }

    public static boolean cancelFromViewer(ServerPlayer viewer, long id) {
        if (!(CheatNpc.doomsday() instanceof DoomsdayPower power)) return false;
        ActiveCast cast = power.viewers.get(viewer.getUUID());
        if (cast == null || cast.id != id || viewer.level() != cast.level) return false;
        if (power.nativeCast.age(cast.nativeCast) < PRESSURE_TICK) power.finish(cast.npc, cast, true);
        return true;
    }

    private static boolean eligible(PlayerNpcEntity npc, ServerLevel level) {
        return npc.level() == level && npc.isAlive() && !npc.isRemoved() && !npc.isNoAi()
                && !npc.isPassenger() && !npc.isSleeping() && !npc.isInWater();
    }

    private static boolean hasImpactChunk(PlayerNpcEntity npc, ServerLevel level) {
        double yaw = Math.toRadians(npc.getYRot());
        BlockPos point = BlockPos.containing(npc.getX() - IMPACT_DISTANCE * Math.sin(yaw), npc.getY(),
                npc.getZ() + IMPACT_DISTANCE * Math.cos(yaw));
        return level.hasChunkAt(point) && level.getWorldBorder().isWithinBounds(point);
    }

    private static boolean ensureRing(PlayerNpcEntity npc) {
        Item item = BuiltInRegistries.ITEM.getOptional(RINGS).orElse(null);
        if (item == null) return false;
        if (hasRing(npc, item)) return true;
        var inventory = npc.getInventory();
        ItemStack ring = new ItemStack(item);
        return inventory.canAddItem(ring) && inventory.addItem(ring).isEmpty();
    }

    private static boolean hasRing(PlayerNpcEntity npc, Item item) {
        var inventory = npc.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (inventory.getItem(i).is(item)) return true;
        }
        return false;
    }

    private static int failure(CommandContext<CommandSourceStack> context, String message) {
        context.getSource().sendFailure(Component.literal(message));
        return 0;
    }

    private record ActiveCast(PlayerNpcEntity npc, ServerLevel level, DoomsdayCaster proxy, Object nativeCast, long id, UUID viewer, boolean preview, CastHand hand) {}

    private static final class Windup {
        final ServerLevel level;
        final ServerPlayer viewer;
        final boolean preview;
        final boolean automatic;
        final float yaw;
        final float pitch;
        long startAt;
        CastHand hand;

        Windup(ServerLevel level, ServerPlayer viewer, boolean preview, boolean automatic, float yaw, float pitch) {
            this.level = level;
            this.viewer = viewer;
            this.preview = preview;
            this.automatic = automatic;
            this.yaw = yaw;
            this.pitch = pitch;
        }
    }

    /** The ring stays reserved in inventory. The windup borrows only its appearance. */
    private static final class CastHand {
        final ItemStack previous;
        ItemStack displayed;

        CastHand(PlayerNpcEntity npc, Item ring) {
            previous = npc.getMainHandItem();
            npc.setMainHandItemForAi(new ItemStack(ring));
            displayed = npc.getMainHandItem();
        }

        void hide(PlayerNpcEntity npc) {
            npc.setMainHandItemForAi(ItemStack.EMPTY);
            displayed = npc.getMainHandItem();
        }

        void restore(PlayerNpcEntity npc) {
            if (npc.getMainHandItem() == displayed) {
                npc.setMainHandItemForAi(previous);
            } else if (!previous.isEmpty()) {
                ItemStack remaining = npc.getInventory().addItem(previous);
                if (!remaining.isEmpty()) npc.spawnAtLocation(remaining);
            }
        }
    }
}
