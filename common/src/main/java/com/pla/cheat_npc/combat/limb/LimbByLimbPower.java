package com.pla.cheat_npc.combat.limb;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.pla.cheat_npc.CheatNpc;
import com.pla.cheat_npc.combat.CombatPower;
import com.pla.cheat_npc.combat.limb.mixin.LimbServerLevelAccess;
import com.pla.cheat_npc.command.CheatCommands;
import com.pla.cheat_npc.config.CheatConfig;
import com.pla.cheat_npc.entity.CheatNpcState;
import com.pla.smart_npc.clazz.PlayerNpcInterest;
import com.pla.smart_npc.entity.PlayerNpcEntity;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.TickEvent;
import dev.architectury.platform.Platform;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.selector.EntitySelectorParser;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

public final class LimbByLimbPower implements CombatPower {
    private static final String MOD = "limbbylimb";
    private static final String VERSION = "0.4.2";
    private static final int MIN_COOLDOWN = 30 * 20;
    private static final int MAX_COOLDOWN = 45 * 20;
    private static final int APPROACH_TICKS = 100;
    private static final int MAX_RANGE = 16;
    private static final int SETTLE_TICKS = 8;
    private static final float[] FOLLOW_UP_CHANCES = {0.5F, 0.2F, 0.1F};
    private final LimbNative nativeGrab;
    private final Map<PlayerNpcEntity, Sequence> sequences = new HashMap<>();

    private LimbByLimbPower(LimbNative nativeGrab) {
        this.nativeGrab = nativeGrab;
    }

    public static boolean isSupported() {
        return Platform.isModLoaded(MOD) && VERSION.equals(Platform.getMod(MOD).getVersion());
    }

    public static CombatPower load() {
        if (!isSupported()) return CombatPower.NONE;
        try {
            LimbByLimbPower power = new LimbByLimbPower(new LimbNative());
            TickEvent.SERVER_POST.register(server -> power.releaseRemoved());
            LifecycleEvent.SERVER_STOPPING.register(server -> new ArrayList<>(power.sequences.keySet()).forEach(power::stop));
            return power;
        } catch (ReflectiveOperationException | LinkageError error) {
            CheatNpc.LOGGER.warn("Limb by Limb integration is unavailable", error);
            return CombatPower.NONE;
        }
    }

    @Override
    public void addCommands(LiteralArgumentBuilder<CommandSourceStack> cheat) {
        cheat.then(Commands.literal("limb").then(CheatCommands.npcArgument()
                .then(Commands.argument("target", StringArgumentType.greedyString()).suggests(this::suggestTargets).executes(this::force))));
    }

    private CompletableFuture<Suggestions> suggestTargets(CommandContext<CommandSourceStack> context, SuggestionsBuilder builder) {
        if (builder.getRemaining().startsWith("@")) return EntityArgument.entities().listSuggestions(context, builder);
        PlayerNpcEntity npc = CheatCommands.findNpc(context.getSource(), StringArgumentType.getString(context, "name"));
        if (npc == null || !(npc.level() instanceof ServerLevel level)) return builder.buildFuture();
        var names = level.getEntitiesOfClass(LivingEntity.class, npc.getBoundingBox().inflate(MAX_RANGE),
                        target -> (target instanceof Player || target instanceof PlayerNpcEntity) && targetable(npc, target))
                .stream().map(target -> StringArgumentType.escapeIfRequired(target.getName().getString())).distinct().sorted().toList();
        return SharedSuggestionProvider.suggest(names, builder);
    }

    private List<LivingEntity> findTargets(CommandContext<CommandSourceStack> context, PlayerNpcEntity npc, ServerLevel level)
            throws CommandSyntaxException {
        String target = StringArgumentType.getString(context, "target");
        if (target.startsWith("@")) {
            var reader = new StringReader(target);
            var selector = new EntitySelectorParser(reader, Commands.hasPermission(Commands.LEVEL_GAMEMASTERS).test(context.getSource())).parse();
            reader.skipWhitespace();
            if (reader.canRead()) throw CommandSyntaxException.BUILT_IN_EXCEPTIONS.dispatcherUnknownArgument().createWithContext(reader);
            return selector.findEntities(context.getSource().withLevel(level).withPosition(npc.position()))
                    .stream().filter(LivingEntity.class::isInstance).map(LivingEntity.class::cast).toList();
        }
        String name = target.startsWith("\"") || target.startsWith("'") ? new StringReader(target).readString() : target.strip();
        return level.getEntitiesOfClass(LivingEntity.class, npc.getBoundingBox().inflate(MAX_RANGE),
                entity -> (entity instanceof PlayerNpcEntity || entity instanceof Player) && entity.getName().getString().equalsIgnoreCase(name));
    }

    private int force(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        PlayerNpcEntity npc = CheatCommands.findNpc(context);
        if (npc == null) return 0;
        if (CheatNpc.combat().controlsMovement(npc)) return failure(context, "This Smart NPC is already performing a cheat ability.");
        if (npc.hasInterest(PlayerNpcInterest.CAUTIOUS)) return failure(context, "Cautious Smart NPCs cannot use Limb by Limb.");
        if (!(npc.level() instanceof ServerLevel level) || !eligible(npc)) return failure(context, "This Smart NPC cannot grab right now.");
        var targets = findTargets(context, npc, level);
        if (targets.isEmpty()) return failure(context, "No target matched within the Smart NPC's level or nearby by name.");
        if (targets.stream().noneMatch(nativeGrab::canGrab)) return failure(context, "Limb by Limb does not support that target.");
        var victim = targets.stream().filter(target -> targetable(npc, target) && !nativeGrab.availableLimbs(target).isEmpty())
                .min(Comparator.comparingDouble(npc::distanceToSqr)).orElse(null);
        if (victim == null) return failure(context, "Choose an eligible target within 16 blocks of the Smart NPC.");
        sequences.put(npc, new Sequence(level, victim));
        context.getSource().sendSuccess(() -> Component.literal(npc.getName().getString() + " will grab " + victim.getName().getString() + "."), true);
        return 1;
    }

    @Override
    public boolean controlsMovement(PlayerNpcEntity npc) {
        return npc.level() instanceof ServerLevel && sequences.containsKey(npc);
    }

    @Override
    public boolean locksTravel(PlayerNpcEntity npc) {
        Sequence sequence = sequences.get(npc);
        return sequence != null && sequence.grabber != null;
    }

    @Override
    public void tick(PlayerNpcEntity npc) {
        Sequence sequence = sequences.get(npc);
        if (sequence != null) {
            try {
                advance(npc, sequence);
            } catch (RuntimeException error) {
                CheatNpc.LOGGER.warn("Could not continue Limb by Limb for {}", npc.getName().getString(), error);
                stop(npc);
            }
            return;
        }
        double chance = CheatConfig.get().limbByLimbChance();
        if (chance == 0.0 || !(npc.level() instanceof ServerLevel level) || CheatNpc.combat().controlsMovement(npc)) return;
        LivingEntity target = npc.getTarget();
        if (target == null || !eligible(npc) || !targetable(npc, target)) return;
        long now = level.getGameTime();
        long deadline = CheatNpcState.of(npc).nextLimbAttemptTime();
        if (deadline == 0) {
            setCooldown(npc, now);
        } else if (now >= deadline) {
            float roll = npc.getRandom().nextFloat();
            if (roll < chance && !nativeGrab.availableLimbs(target).isEmpty()) {
                sequences.put(npc, new Sequence(level, target));
            } else {
                setCooldown(npc, now);
            }
        }
    }

    private void advance(PlayerNpcEntity npc, Sequence sequence) {
        LivingEntity victim = sequence.victim;
        if (!eligible(npc) || !victim.isAlive() || victim.isRemoved() || victim.level() != sequence.level || npc.level() != sequence.level) {
            stop(npc);
            return;
        }
        if (sequence.grabber == null) {
            approach(npc, sequence);
            return;
        }
        LimbGrabber grabber = sequence.grabber;
        Object hold = nativeGrab.hold(grabber);
        if (hold == null) {
            stop(npc);
            return;
        }
        npc.getNavigation().stop();
        npc.setDeltaMovement(Vec3.ZERO);
        npc.setCurrentAiState("ai.cheat_npc.limb");
        grabber.copyNpc();
        if (grabber.getVehicle() == victim) {
            victim.positionRider(grabber);
            npc.setPos(grabber.position());
        } else if (victim.getVehicle() == grabber) {
            LimbShortArms.begin(victim);
            try {
                ((LimbServerLevelAccess) sequence.level).cheatNpc$tickPassenger(grabber, victim);
            } finally {
                LimbShortArms.end();
            }
        }
        if (!victim.isAlive() || nativeGrab.hold(grabber) != hold) {
            stop(npc);
            return;
        }
        if (sequence.level.getGameTime() < sequence.tearAt || nativeGrab.tearing(hold) != null || nativeGrab.splitting(hold)) return;
        if (sequence.tears > 0) {
            int followUp = sequence.tears - 1;
            if (followUp >= FOLLOW_UP_CHANCES.length || npc.getRandom().nextFloat() >= FOLLOW_UP_CHANCES[followUp]) {
                stop(npc);
                return;
            }
        }
        var available = nativeGrab.availableLimbs(victim);
        if (available.isEmpty()) {
            stop(npc);
            return;
        }
        // A native split is one more eligible move alongside the remaining individual limbs.
        boolean canSplit = nativeGrab.canSplit(grabber, victim);
        int choice = npc.getRandom().nextInt(available.size() + (canSplit ? 1 : 0));
        if (choice == available.size()) {
            nativeGrab.split(grabber, victim);
            if (nativeGrab.splitting(hold)) return;
            choice = npc.getRandom().nextInt(available.size());
        }
        nativeGrab.tear(grabber, victim, available.get(choice));
        if (nativeGrab.tearing(hold) == null) stop(npc);
        else sequence.tears++;
    }

    private void approach(PlayerNpcEntity npc, Sequence sequence) {
        LivingEntity victim = sequence.victim;
        long now = sequence.level.getGameTime();
        if (!targetable(npc, victim) || now >= sequence.approachUntil) {
            stop(npc);
            return;
        }
        npc.getLookControl().setLookAt(victim, 45.0F, 40.0F);
        if (victim.getBoundingBox().distanceToSqr(npc.getEyePosition()) > nativeGrab.reach * nativeGrab.reach || !npc.hasLineOfSight(victim)) {
            if (now >= sequence.pathAt) {
                sequence.pathAt = now + 10;
                npc.getNavigation().moveTo(victim, 1.0);
            }
            return;
        }
        npc.lookAt(EntityAnchorArgument.Anchor.EYES, victim.getEyePosition());
        npc.setYBodyRot(npc.getYRot());
        npc.setYHeadRot(npc.getYRot());
        npc.getNavigation().stop();
        npc.setDeltaMovement(Vec3.ZERO);
        LimbGrabber grabber = new LimbGrabber(sequence.level, npc);
        sequence.grabber = grabber;
        nativeGrab.grab(grabber, victim);
        if (nativeGrab.hold(grabber) == null) {
            stop(npc);
            return;
        }
        sequence.tearAt = now + SETTLE_TICKS;
        if (victim.getVehicle() == grabber) {
            sequence.lifted = true;
            LimbShortArms.begin(victim);
            try {
                grabber.positionRider(victim);
            } finally {
                LimbShortArms.end();
            }
        }
    }

    @Override
    public void stop(PlayerNpcEntity npc) {
        Sequence sequence = sequences.remove(npc);
        if (sequence == null) return;
        try {
            if (sequence.grabber != null) nativeGrab.release(sequence.grabber);
        } catch (RuntimeException error) {
            CheatNpc.LOGGER.warn("Could not finish the native Limb by Limb hold for {}", npc.getName().getString(), error);
        } finally {
            if (sequence.grabber != null) sequence.grabber.discard();
            settleReleasedMob(sequence);
            npc.getNavigation().stop();
            setCooldown(npc, sequence.level.getGameTime());
        }
    }

    private static void settleReleasedMob(Sequence sequence) {
        // Vanilla NoAI mobs have no travel step to fall the last few pixels after a dismount.
        if (sequence.lifted && sequence.victim instanceof Mob mob && mob.isAlive() && mob.isNoAi()
                && !mob.isNoGravity() && !mob.isPassenger() && mob.level() == sequence.level) {
            mob.move(MoverType.SELF, new Vec3(0, -1, 0));
        }
    }

    private void releaseRemoved() {
        if (sequences.isEmpty()) return;
        for (var entry : new ArrayList<>(sequences.entrySet())) {
            PlayerNpcEntity npc = entry.getKey();
            Sequence sequence = entry.getValue();
            if (!npc.isAlive() || npc.isRemoved() || !sequence.victim.isAlive() || sequence.victim.isRemoved()
                    || npc.level() != sequence.level || sequence.victim.level() != sequence.level) stop(npc);
        }
    }

    private static void setCooldown(PlayerNpcEntity npc, long now) {
        CheatNpcState.of(npc).deferLimbAttempt(now + npc.getRandom().nextIntBetweenInclusive(MIN_COOLDOWN, MAX_COOLDOWN));
    }

    private boolean targetable(PlayerNpcEntity npc, LivingEntity target) {
        return target != npc && target.level() == npc.level() && target.isAlive() && !target.isRemoved() && !npc.isAlliedTo(target)
                && !target.isSpectator() && !(target instanceof Player player && player.getAbilities().invulnerable)
                && !target.isPassenger() && !target.isVehicle() && npc.distanceToSqr(target) <= MAX_RANGE * MAX_RANGE
                && !(target instanceof PlayerNpcEntity other && CheatNpc.combat().controlsMovement(other))
                && nativeGrab.canGrab(target) && !nativeGrab.isHeld(target);
    }

    private boolean eligible(PlayerNpcEntity npc) {
        return npc.isAlive() && !npc.isRemoved() && !npc.isNoAi() && !npc.hasInterest(PlayerNpcInterest.CAUTIOUS)
                && !npc.isPassenger() && !npc.isVehicle() && !npc.isSleeping() && !npc.isFallFlying() && !nativeGrab.isHeld(npc);
    }

    private static int failure(CommandContext<CommandSourceStack> context, String message) {
        context.getSource().sendFailure(Component.literal(message));
        return 0;
    }

    private static final class Sequence {
        final ServerLevel level;
        final LivingEntity victim;
        final long approachUntil;
        long pathAt;
        long tearAt;
        int tears;
        boolean lifted;
        LimbGrabber grabber;

        Sequence(ServerLevel level, LivingEntity victim) {
            this.level = level;
            this.victim = victim;
            approachUntil = level.getGameTime() + APPROACH_TICKS;
        }
    }
}
