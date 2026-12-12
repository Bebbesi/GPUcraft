package com.oalgocraft.core.events;

import com.oalgocraft.core.OalgoCraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BrushableBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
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
@EventBusSubscriber(modid = OalgoCraft.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class BlockEntityTypeFixes {
    private BlockEntityTypeFixes() {}

    @SubscribeEvent
    public static void onAddBlocks(BlockEntityTypeAddBlocksEvent event) {
        List<Block> missing = new ArrayList<>();
        for (Block block : BuiltInRegistries.BLOCK) {
            if (block instanceof BrushableBlock && !BlockEntityType.BRUSHABLE_BLOCK.isValid(block.defaultBlockState())) {
                missing.add(block);
            }
        }
        if (missing.isEmpty()) return;
        event.modify(BlockEntityType.BRUSHABLE_BLOCK, missing.toArray(Block[]::new));
        OalgoCraft.LOG.info("[oalgocraft] made {} modded brushable blocks valid for minecraft:brushable_block: {}",
                missing.size(), missing.stream().map(b -> BuiltInRegistries.BLOCK.getKey(b).toString()).toList());
    }
}
