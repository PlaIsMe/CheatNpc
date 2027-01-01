package com.pla.cheat_npc.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.pla.cheat_npc.CheatNpc;
import com.pla.cheat_npc.entity.CheatNpcState;
import com.pla.smart_npc.entity.PlayerNpcEntity;
import com.pla.smart_npc.util.PlayerNpcForceTickManager;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;

import java.util.Set;
import java.util.TreeSet;

public final class CheatCommands {
    private CheatCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        var cheat = Commands.literal("cheat").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
        cheat.then(Commands.literal("creative").then(npcArgument()
                .then(Commands.literal("on").executes(context -> creative(context, true)))
                .then(Commands.literal("off").executes(context -> creative(context, false)))));
        CheatNpc.combat().addCommands(cheat);
        dispatcher.register(Commands.literal("smart_npc").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)).then(cheat));
    }

    public static RequiredArgumentBuilder<CommandSourceStack, String> npcArgument() {
        return Commands.argument("name", StringArgumentType.string()).suggests((context, builder) -> {
            Set<String> names = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
            for (ServerLevel level : context.getSource().getServer().getAllLevels()) {
                for (Entity entity : level.getAllEntities()) {
                    if (entity instanceof PlayerNpcEntity npc && npc.isAlive()) {
                        names.add(StringArgumentType.escapeIfRequired(npc.getName().getString()));
                    }
                }
            }
            return SharedSuggestionProvider.suggest(names, builder);
        });
    }

    public static PlayerNpcEntity findNpc(CommandContext<CommandSourceStack> context) {
        String name = StringArgumentType.getString(context, "name");
        CommandSourceStack source = context.getSource();
        PlayerNpcEntity npc = findNpc(source, name);
        if (npc == null) source.sendFailure(Component.literal("No loaded Smart NPC named " + name));
        return npc;
    }

    public static PlayerNpcEntity findNpc(CommandSourceStack source, String name) {
        PlayerNpcEntity nearest = null;
        double distance = Double.MAX_VALUE;
        for (Entity entity : source.getLevel().getAllEntities()) {
            if (entity instanceof PlayerNpcEntity npc && matches(npc, name)) {
                double candidate = npc.position().distanceToSqr(source.getPosition());
                if (candidate < distance) {
                    nearest = npc;
                    distance = candidate;
                }
            }
        }
        if (nearest != null) return nearest;
        var tracked = PlayerNpcForceTickManager.chooseRandomByName(source.getServer(), name).filter(PlayerNpcEntity::isAlive);
        if (tracked.isPresent()) return tracked.get();
        for (ServerLevel level : source.getServer().getAllLevels()) {
            if (level == source.getLevel()) continue;
            for (Entity entity : level.getAllEntities()) {
                if (entity instanceof PlayerNpcEntity npc && matches(npc, name)) return npc;
            }
        }
        return null;
    }

    private static boolean matches(PlayerNpcEntity npc, String name) {
        return npc.isAlive() && npc.getName().getString().equalsIgnoreCase(name);
    }

    private static int creative(CommandContext<CommandSourceStack> context, boolean enabled) {
        PlayerNpcEntity npc = findNpc(context);
        if (npc == null) return 0;
        CheatNpcState.of(npc).setCreative(npc, enabled);
        context.getSource().sendSuccess(() -> Component.literal(npc.getName().getString() + " creative " + (enabled ? "on" : "off")), true);
        return 1;
    }
}
