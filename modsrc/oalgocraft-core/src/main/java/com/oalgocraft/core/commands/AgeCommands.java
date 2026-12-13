package com.oalgocraft.core.commands;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.oalgocraft.core.events.SpawnGateEvents;
import com.oalgocraft.core.progression.AgeState;
import com.oalgocraft.core.progression.QuestAgeProgression;
import com.oalgocraft.core.rules.AgeRules;
import com.oalgocraft.core.rules.ItemAges;
import com.oalgocraft.core.rules.RulesManager;
import com.oalgocraft.core.rules.StructureGate;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;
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
                .then(Commands.literal("spawncheck")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.argument("entity", ResourceLocationArgument.id())
                                .then(Commands.argument("target", EntityArgument.player())
                                        .executes(ctx -> spawnCheck(ctx.getSource(), ResourceLocationArgument.getId(ctx, "entity"),
                                                EntityArgument.getPlayer(ctx, "target"))))))
                .then(Commands.literal("structure")
                        .then(Commands.literal("check")
                                .then(Commands.argument("structure", ResourceLocationArgument.id())
                                        .executes(ctx -> checkStructure(ctx.getSource(), ResourceLocationArgument.getId(ctx, "structure")))))
                        .then(Commands.literal("here")
                                .requires(source -> source.hasPermission(2))
                                .then(Commands.argument("target", EntityArgument.player())
                                        .executes(ctx -> structuresHere(ctx.getSource(), EntityArgument.getPlayer(ctx, "target")))))
                        .then(Commands.literal("inspect")
                                .requires(source -> source.hasPermission(2))
                                .then(Commands.argument("target", EntityArgument.player())
                                        .executes(ctx -> inspectStructures(ctx.getSource(), EntityArgument.getPlayer(ctx, "target"))))))
                .then(Commands.literal("dump")
                        .requires(source -> source.hasPermission(2))
                        .executes(ctx -> dump(ctx.getSource())))
                .then(Commands.literal("boss")
                        .then(Commands.literal("unlock")
                                .requires(source -> source.hasPermission(2))
                                .then(Commands.argument("targets", EntityArgument.players())
                                        .executes(ctx -> unlockBoss(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets")))))));
    }

    /**
     * Asks the spawn rules whether a natural spawn of this mob next to the player would be allowed: posts the same
     * {@link MobSpawnEvent.PositionCheck} the natural spawner posts (every mod's handler runs, the Age gate included)
     * for a mob that is never added to the world. Light and space checks are not part of the answer.
     */
    private static int spawnCheck(CommandSourceStack source, ResourceLocation id, ServerPlayer player) {
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(null);
        if (type == null) {
            source.sendFailure(Component.literal("Unknown entity type: " + id));
            return 0;
        }
        ServerLevel level = player.serverLevel();
        if (!(type.create(level) instanceof Mob mob)) {
            source.sendFailure(Component.literal(id + " is not a mob"));
            return 0;
        }
        mob.moveTo(player.getX(), player.getY(), player.getZ(), 0.0F, 0.0F);
        MobSpawnEvent.PositionCheck check = new MobSpawnEvent.PositionCheck(mob, level, MobSpawnType.NATURAL, null);
        NeoForge.EVENT_BUS.post(check);
        boolean refused = check.getResult() == MobSpawnEvent.PositionCheck.Result.FAIL;
        int typeAge = SpawnGateEvents.typeAge(type, RulesManager.server().rules());
        int nearby = SpawnGateEvents.highestNearbyAge(level, player.getX(), player.getZ());
        String kind = SpawnGateEvents.isHostile(mob) ? "hostile" : "not hostile";
        source.sendSuccess(() -> Component.literal(id + " (" + kind + ", Age " + typeAge + ") near "
                + player.getGameProfile().getName() + " (highest nearby Age " + nearby + "): natural spawn "
                + (refused ? "refused" : "allowed")), false);
        mob.discard();
        return refused ? 0 : 1;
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
            // Registry snapshot for the offline validators (scripts/check_quest_content.py, validate_ages.py).
            java.nio.file.Path dir = source.getServer().getServerDirectory().resolve("oalgocraft_dump");
            java.nio.file.Files.createDirectories(dir);
            java.nio.file.Files.writeString(dir.resolve("item_ages.tsv"), out.toString());
            writeIds(dir.resolve("items.txt"), BuiltInRegistries.ITEM.keySet());
            writeIds(dir.resolve("blocks.txt"), BuiltInRegistries.BLOCK.keySet());
            writeIds(dir.resolve("entities.txt"), BuiltInRegistries.ENTITY_TYPE.keySet());
            writeIds(dir.resolve("dimensions.txt"), source.getServer().levelKeys().stream().map(k -> k.location()).toList());
            writeIds(dir.resolve("biomes.txt"), source.getServer().registryAccess()
                    .registryOrThrow(net.minecraft.core.registries.Registries.BIOME).keySet());
            writeIds(dir.resolve("structures.txt"), source.getServer().registryAccess()
                    .registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE).keySet());
            int recipes = writeRecipes(source, dir.resolve("recipes.tsv"));
            writeEntities(dir.resolve("entity_types.tsv"));
            writeItemTags(dir.resolve("item_tags.tsv"));
            writeDimensionBiomes(source, dir.resolve("dimension_biomes.tsv"));
            writeStructureAges(source, dir.resolve("structure_ages.tsv"));
            source.sendSuccess(() -> Component.literal("Recipe graph: " + recipes + " recipes -> " + dir.resolve("recipes.tsv")), false);
        } catch (java.io.IOException e) {
            source.sendFailure(Component.literal("Could not write " + file + ": " + e.getMessage()));
            return 0;
        }
        StringBuilder summary = new StringBuilder("Items per Age:");
        for (int a = 0; a <= 16; a++) summary.append(' ').append(a).append('=').append(perAge[a]);
        source.sendSuccess(() -> Component.literal(summary + " -> " + file.toAbsolutePath()), false);
        return BuiltInRegistries.ITEM.size();
    }

    /**
     * Recipe graph for the quest generator: one line per recipe with its type, result and one representative item per
     * ingredient (the earliest-Age item the ingredient accepts). Recipes whose result can't be computed outside a crafting
     * context are skipped.
     */
    private static int writeRecipes(CommandSourceStack source, java.nio.file.Path path) throws java.io.IOException {
        var server = source.getServer();
        com.oalgocraft.core.rules.ItemAges ages = com.oalgocraft.core.rules.RulesManager.server();
        StringBuilder out = new StringBuilder("recipe\ttype\tresult\tcount\tingredients\n");
        int n = 0;
        for (net.minecraft.world.item.crafting.RecipeHolder<?> holder : server.getRecipeManager().getRecipes()) {
            try {
                var recipe = holder.value();
                net.minecraft.world.item.ItemStack result = recipe.getResultItem(server.registryAccess());
                if (result == null || result.isEmpty()) continue;
                ResourceLocation type = BuiltInRegistries.RECIPE_TYPE.getKey(recipe.getType());
                StringBuilder ingredients = new StringBuilder();
                for (net.minecraft.world.item.crafting.Ingredient ingredient : recipe.getIngredients()) {
                    if (ingredient.isEmpty()) continue;
                    net.minecraft.world.item.ItemStack[] options = ingredient.getItems();
                    if (options.length == 0) continue;
                    if (ingredients.length() > 0) ingredients.append(',');
                    // A tag ingredient accepts several items: record the one from the earliest Age, i.e. the
                    // earliest point at which a player can satisfy it.
                    net.minecraft.world.item.ItemStack best = options[0];
                    int bestAge = ages.age(best);
                    for (int o = 1; o < options.length && bestAge > 1; o++) {
                        int a = ages.age(options[o]);
                        if (a < bestAge) { best = options[o]; bestAge = a; }
                    }
                    ingredients.append(BuiltInRegistries.ITEM.getKey(best.getItem()));
                }
                out.append(holder.id()).append('\t').append(type).append('\t')
                        .append(BuiltInRegistries.ITEM.getKey(result.getItem())).append('\t').append(result.getCount())
                        .append('\t').append(ingredients).append('\n');
                n++;
            } catch (RuntimeException ignored) {
                // special recipes (map cloning, fireworks, mod dynamic recipes) have no static result
            }
        }
        java.nio.file.Files.writeString(path, out.toString());
        return n;
    }

    /** Entity types with their spawn category, so generated kill tasks only target real creatures. */
    private static void writeEntities(java.nio.file.Path path) throws java.io.IOException {
        StringBuilder out = new StringBuilder("entity\tcategory\tsummonable\tfire_immune\ttags\n");
        for (net.minecraft.world.entity.EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            String tags = type.builtInRegistryHolder().tags().map(t -> t.location().toString()).sorted()
                    .collect(java.util.stream.Collectors.joining(","));
            out.append(BuiltInRegistries.ENTITY_TYPE.getKey(type)).append('\t').append(type.getCategory().getName())
                    .append('\t').append(type.canSummon()).append('\t').append(type.fireImmune())
                    .append('\t').append(tags).append('\n');
        }
        java.nio.file.Files.writeString(path, out.toString());
    }

    /** Item -> tags, used to drop technical items (e.g. c:hidden_from_recipe_viewers) from generated quests. */
    private static void writeItemTags(java.nio.file.Path path) throws java.io.IOException {
        StringBuilder out = new StringBuilder("item\ttags\n");
        for (Item item : BuiltInRegistries.ITEM) {
            String tags = item.builtInRegistryHolder().tags().map(t -> t.location().toString()).sorted()
                    .collect(java.util.stream.Collectors.joining(","));
            out.append(BuiltInRegistries.ITEM.getKey(item)).append('\t').append(tags).append('\n');
        }
        java.nio.file.Files.writeString(path, out.toString());
    }

    /** Biomes each loaded dimension's generator can actually place, so exploration quests never target an unused biome. */
    /** {@code /oalgocraft structure check <id>}: the Age a structure needs and the ages.json rule that gives it. */
    private static int checkStructure(CommandSourceStack source, ResourceLocation id) {
        var registry = source.getServer().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
        net.minecraft.world.level.levelgen.structure.Structure structure = registry.get(id);
        if (structure == null) {
            source.sendFailure(Component.literal("Unknown structure: " + id));
            return 0;
        }
        AgeRules.Resolution r = StructureGate.resolve(source.getServer().registryAccess(), structure);
        source.sendSuccess(() -> Component.literal(id + " belongs to Age " + r.age() + " (" + r.describe() + ")"
                + (StructureGate.rules().enabled() ? "" : "; structure gating is off")), false);
        return r.age();
    }

    /** {@code /oalgocraft structure here <player>}: structures with a piece where the player stands, and whether each is open to them. */
    private static int structuresHere(CommandSourceStack source, ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        net.minecraft.core.BlockPos pos = player.blockPosition();
        int age = StructureGate.gateAge(player);
        StringBuilder out = new StringBuilder();
        int n = 0;
        for (var structure : level.structureManager().getAllStructuresAt(pos).keySet()) {
            if (!level.structureManager().getStructureWithPieceAt(pos, structure).isValid()) continue;
            int sAge = StructureGate.age(level.registryAccess(), structure);
            out.append(n++ == 0 ? "" : ", ").append(StructureGate.id(level.registryAccess(), structure))
                    .append(" (Age ").append(sAge).append(sAge > age ? ", locked" : ", open").append(')');
        }
        String name = player.getGameProfile().getName();
        String text = n == 0 ? name + " is not inside any structure piece at " + pos.toShortString()
                : name + " at " + pos.toShortString() + " is inside: " + out;
        source.sendSuccess(() -> Component.literal(text), false);
        return n;
    }

    /**
     * {@code /oalgocraft structure inspect <player>}: every structure referenced by the player's chunk, with its Age,
     * whether it is locked for the player, its bounding box, and up to five containers inside its pieces (where the
     * loot is). For admins and for testing the gate.
     */
    private static int inspectStructures(CommandSourceStack source, ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        int age = StructureGate.gateAge(player);
        var manager = level.structureManager();
        int n = 0;
        for (var structure : manager.getAllStructuresAt(player.blockPosition()).keySet()) {
            for (var start : manager.startsForStructure(net.minecraft.core.SectionPos.of(player.blockPosition()), structure)) {
                var box = start.getBoundingBox();
                java.util.List<String> containers = new java.util.ArrayList<>();
                for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4 && containers.size() < 5; cx++) {
                    for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4 && containers.size() < 5; cz++) {
                        if (!level.hasChunk(cx, cz)) continue;
                        for (var be : level.getChunk(cx, cz).getBlockEntities().values()) {
                            if (!(be instanceof net.minecraft.world.Container) || !manager.structureHasPieceAt(be.getBlockPos(), start)) continue;
                            containers.add(be.getBlockPos().toShortString() + " "
                                    + BuiltInRegistries.BLOCK.getKey(be.getBlockState().getBlock()).getPath());
                            if (containers.size() >= 5) break;
                        }
                    }
                }
                int sAge = StructureGate.age(level.registryAccess(), structure);
                String text = StructureGate.id(level.registryAccess(), structure) + " Age " + sAge
                        + (sAge > age ? " (locked for " : " (open for ") + player.getGameProfile().getName() + "), box "
                        + box.minX() + " " + box.minY() + " " + box.minZ() + " -> " + box.maxX() + " " + box.maxY() + " " + box.maxZ()
                        + ", " + start.getPieces().size() + " pieces, containers: " + (containers.isEmpty() ? "none loaded" : String.join("; ", containers));
                source.sendSuccess(() -> Component.literal(text), false);
                n++;
            }
        }
        if (n == 0) source.sendSuccess(() -> Component.literal("No structure is referenced by the chunk at " + player.blockPosition().toShortString()), false);
        return n;
    }

    /**
     * Every registered structure with its Age, the rule that gives it, and the dimensions whose generator can place it
     * (a structure set with a placement for it there). Read by validate_ages.py and gen_codex.py.
     */
    private static void writeStructureAges(CommandSourceStack source, java.nio.file.Path path) throws java.io.IOException {
        var server = source.getServer();
        var registry = server.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
        java.util.TreeMap<String, String> rows = new java.util.TreeMap<>();
        for (var entry : registry.entrySet()) {
            var holder = registry.wrapAsHolder(entry.getValue());
            java.util.TreeSet<String> dims = new java.util.TreeSet<>();
            for (ServerLevel level : server.getAllLevels()) {
                if (!level.getChunkSource().getGeneratorState().getPlacementsForStructure(holder).isEmpty()) {
                    dims.add(level.dimension().location().toString());
                }
            }
            AgeRules.Resolution r = StructureGate.resolve(server.registryAccess(), entry.getValue());
            rows.put(entry.getKey().location().toString(), r.age() + "\t" + r.describe() + "\t" + String.join(",", dims));
        }
        StringBuilder out = new StringBuilder("structure\tage\tsource\tdimensions\n");
        rows.forEach((id, row) -> out.append(id).append('\t').append(row).append('\n'));
        java.nio.file.Files.writeString(path, out.toString());
    }

    private static void writeDimensionBiomes(CommandSourceStack source, java.nio.file.Path path) throws java.io.IOException {
        StringBuilder out = new StringBuilder("dimension\tbiome\n");
        for (net.minecraft.server.level.ServerLevel level : source.getServer().getAllLevels()) {
            String dim = level.dimension().location().toString();
            java.util.TreeSet<String> biomes = new java.util.TreeSet<>();
            for (net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome> holder
                    : level.getChunkSource().getGenerator().getBiomeSource().possibleBiomes()) {
                holder.unwrapKey().ifPresent(k -> biomes.add(k.location().toString()));
            }
            for (String b : biomes) out.append(dim).append('\t').append(b).append('\n');
        }
        java.nio.file.Files.writeString(path, out.toString());
    }

    private static void writeIds(java.nio.file.Path path, Collection<ResourceLocation> ids) throws java.io.IOException {
        java.nio.file.Files.write(path, ids.stream().map(ResourceLocation::toString).sorted().toList());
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
