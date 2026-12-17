package com.oalgocraft.core.events;

import com.oalgocraft.core.OalgoCraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BrushableBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.BlockEntityTypeAddBlocksEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Mods that register their own suspicious blocks as plain {@link BrushableBlock}s reuse vanilla's
 * {@code minecraft:brushable_block} block entity without adding their block to its valid blocks. Vanilla then refuses
 * to create the block entity ("Invalid block entity minecraft:brushable_block ... got hybrid_aquatic:suspicious_red_sand")
 * and throws inside the server tick the first time the block ticks, which crashes the server. Hybrid Aquatic 1.7.5
 * generates such blocks in the world (suspicious sand disks), so a player digging next to one could crash the server;
 * reproduced on the test server by placing the block. Every BrushableBlock in the registry is made valid here.
 */
@EventBusSubscriber(modid = OalgoCraft.MOD_ID)
public final class BlockEntityTypeFixes {
    private BlockEntityTypeFixes() {}

    @SubscribeEvent
    public static void onAddBlocks(BlockEntityTypeAddBlocksEvent event) {
        addIfMissing(event, "create", "copycat", "copycats", "wrapped_copycat");
        // Copycats+ then migrates that block entity to its own type, which does not list the block either.
        addIfMissing(event, "copycats", "copycat", "copycats", "wrapped_copycat");
        List<Block> missing = new ArrayList<>();
        for (Block block : BuiltInRegistries.BLOCK) {
            if (block instanceof BrushableBlock && !BlockEntityTypes.BRUSHABLE_BLOCK.isValid(block.defaultBlockState())) {
                missing.add(block);
            }
        }
        if (missing.isEmpty()) return;
        event.modify(BlockEntityTypes.BRUSHABLE_BLOCK, missing.toArray(Block[]::new));
        OalgoCraft.LOG.info("[oalgocraft] made {} modded brushable blocks valid for minecraft:brushable_block: {}",
                missing.size(), missing.stream().map(b -> BuiltInRegistries.BLOCK.getKey(b).toString()).toList());
    }

    /**
     * Copycats+ 3.0.11 registers {@code copycats:wrapped_copycat} as a Create copycat block but never adds it to the valid
     * blocks of {@code create:copycat}, so every access to its block entity throws "Invalid block entity create:copycat":
     * an Oritech reactor explosion touching one crashed the test server, and on a placed one /data get and even
     * /setblock air fail. Looked up by id, so the core mod needs neither mod at compile time.
     */
    private static void addIfMissing(BlockEntityTypeAddBlocksEvent event, String typeNamespace, String typePath,
                                     String blockNamespace, String blockPath) {
        BlockEntityType<?> type = BuiltInRegistries.BLOCK_ENTITY_TYPE
                .getOptional(Identifier.fromNamespaceAndPath(typeNamespace, typePath)).orElse(null);
        Block block = BuiltInRegistries.BLOCK
                .getOptional(Identifier.fromNamespaceAndPath(blockNamespace, blockPath)).orElse(null);
        if (type == null || block == null || type.isValid(block.defaultBlockState())) return;
        try {
            event.modify(type, block);
        } catch (IllegalArgumentException e) {
            // NeoForge refuses a block that does not share the class of the type's other blocks; never stop loading.
            OalgoCraft.LOG.warn("[oalgocraft] could not make {}:{} valid for {}:{}: {}", blockNamespace, blockPath,
                    typeNamespace, typePath, e.getMessage());
            return;
        }
        OalgoCraft.LOG.info("[oalgocraft] made {}:{} valid for block entity {}:{}", blockNamespace, blockPath, typeNamespace, typePath);
    }
}
