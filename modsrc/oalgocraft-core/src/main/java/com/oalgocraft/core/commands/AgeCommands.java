package com.oalgocraft.core.commands;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.oalgocraft.core.progression.AgeState;
import com.oalgocraft.core.progression.QuestAgeProgression;
import com.oalgocraft.core.rules.AgeRules;
import com.oalgocraft.core.rules.ItemAges;
import com.oalgocraft.core.rules.RulesManager;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

import java.util.Collection;

@EventBusSubscriber(modid = "oalgocraft")
public final class AgeCommands {
    private AgeCommands() {
    }

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("oalgocraft")
                .then(Commands.literal("age")
                        .then(Commands.literal("get")
                                .executes(ctx -> getSelf(ctx.getSource()))
                                .then(Commands.argument("target", EntityArgument.player())
                                        .requires(source -> source.hasPermission(2))
                                        .executes(ctx -> getTarget(ctx.getSource(), EntityArgument.getPlayer(ctx, "target")))))
                        .then(Commands.literal("set")
                                .requires(source -> source.hasPermission(2))
                                .then(Commands.argument("targets", EntityArgument.players())
                                        .then(Commands.argument("age", IntegerArgumentType.integer(1, 16))
                                                .executes(ctx -> setTargets(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets"),
                                                        IntegerArgumentType.getInteger(ctx, "age"))))))
                        .then(Commands.literal("unlock")
                                .requires(source -> source.hasPermission(2))
                                .then(Commands.argument("targets", EntityArgument.players())
                                        .then(Commands.argument("age", IntegerArgumentType.integer(1, 16))
                                                .executes(ctx -> unlockTargets(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets"),
                                                        IntegerArgumentType.getInteger(ctx, "age")))))))
                .then(Commands.literal("check")
                        .then(Commands.argument("item", ResourceLocationArgument.id())
                                .executes(ctx -> checkItem(ctx.getSource(), ResourceLocationArgument.getId(ctx, "item").toString()))))
                .then(Commands.literal("dump")
                        .requires(source -> source.hasPermission(2))
                        .executes(ctx -> dump(ctx.getSource())))
                .then(Commands.literal("boss")
                        .then(Commands.literal("unlock")
                                .requires(source -> source.hasPermission(2))
                                .then(Commands.argument("targets", EntityArgument.players())
                                        .executes(ctx -> unlockBoss(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets")))))));
    }

    private static int getSelf(CommandSourceStack source) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("Run this command as a player or specify a target."));
            return 0;
        }
        return getTarget(source, player);
    }

    private static int getTarget(CommandSourceStack source, ServerPlayer player) {
        int age = AgeState.getAge(player);
        AgeRules rules = RulesManager.server().rules();
        source.sendSuccess(() -> Component.literal(player.getGameProfile().getName() + " is in Age " + age + ": " + rules.ageName(age)), false);
        return age;
    }

    private static int setTargets(CommandSourceStack source, Collection<ServerPlayer> players, int age) {
        for (ServerPlayer player : players) AgeState.setAge(player, age, true);
        source.sendSuccess(() -> Component.literal("Set " + players.size() + " player(s) to Age " + age + "."), true);
        return players.size();
    }

    private static int unlockTargets(CommandSourceStack source, Collection<ServerPlayer> players, int age) {
        for (ServerPlayer player : players) QuestAgeProgression.unlockTeam(player, age);
        source.sendSuccess(() -> Component.literal("Unlocked up to Age " + age + " for " + players.size() + " player(s)."), true);
        return players.size();
    }

    private static int checkItem(CommandSourceStack source, String rawId) {
        ResourceLocation id;
        try {
            id = ResourceLocation.parse(rawId);
        } catch (IllegalArgumentException ex) {
            source.sendFailure(Component.literal("Invalid item id: " + rawId));
            return 0;
        }
        Item item = BuiltInRegistries.ITEM.getOptional(id).orElse(null);
        if (item == null) {
            source.sendFailure(Component.literal("Unknown item: " + id));
            return 0;
        }
        ItemAges ages = RulesManager.server();
        AgeRules.Resolution resolution = ages.resolve(item);
        source.sendSuccess(() -> Component.literal(id + " requires Age " + resolution.age() + " (" + resolution.describe() + ")."), false);
        return resolution.age();
    }

    /** Writes every registered item with its resolved Age to oalgocraft_item_ages.tsv in the server directory. */
    private static int dump(CommandSourceStack source) {
        ItemAges ages = RulesManager.server();
        int[] perAge = new int[18];
        StringBuilder out = new StringBuilder("item\tage\tsource\n");
        for (Item item : BuiltInRegistries.ITEM) {
            AgeRules.Resolution r = ages.resolve(item);
            perAge[Math.max(0, Math.min(17, r.age()))]++;
            out.append(BuiltInRegistries.ITEM.getKey(item)).append('\t').append(r.age()).append('\t').append(r.describe()).append('\n');
        }
        java.nio.file.Path file = source.getServer().getServerDirectory().resolve("oalgocraft_item_ages.tsv");
        try {
            java.nio.file.Files.writeString(file, out.toString());
        } catch (java.io.IOException e) {
            source.sendFailure(Component.literal("Could not write " + file + ": " + e.getMessage()));
            return 0;
        }
        StringBuilder summary = new StringBuilder("Items per Age:");
        for (int a = 0; a <= 16; a++) summary.append(' ').append(a).append('=').append(perAge[a]);
        source.sendSuccess(() -> Component.literal(summary + " -> " + file.toAbsolutePath()), false);
        return BuiltInRegistries.ITEM.size();
    }

    private static int unlockBoss(CommandSourceStack source, Collection<ServerPlayer> players) {
        for (ServerPlayer player : players) {
            player.getPersistentData().putBoolean("oalgocraft_boss_unlocked", true);
            player.sendSystemMessage(Component.literal("The Singularity boss encounter is unlocked."));
        }
        source.sendSuccess(() -> Component.literal("Unlocked the final encounter for " + players.size() + " player(s)."), true);
        return players.size();
    }
}
