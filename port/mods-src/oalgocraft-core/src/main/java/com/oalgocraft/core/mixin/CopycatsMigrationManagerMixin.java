package com.oalgocraft.core.mixin;

import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Copycats+ 3.0.11 hooks {@code LevelChunk.setBlockEntity} to migrate old copycat block entities and reads
 * {@code blockEntity.getLevel().registryAccess()} there, but vanilla sets the level only later in that method. When a
 * migration is needed (a Copycats+ block holding Create's own copycat block entity, e.g. {@code copycats:wrapped_copycat})
 * this threw a NullPointerException in the server tick: a hopper next to such a block crashed the test server.
 * Giving the block entity its level first (vanilla does the same a few lines later) lets the migration run.
 * {@link Pseudo}: without Copycats+ the class is never loaded and this mixin does nothing.
 */
@Pseudo
@Mixin(targets = "com.copycatsplus.copycats.foundation.copycat.MigrationManager", remap = false)
public abstract class CopycatsMigrationManagerMixin {
    @Inject(method = "migrateBlockEntity", at = @At("HEAD"), require = 0)
    private static void oalgocraft$levelBeforeMigration(LevelChunk chunk, BlockEntity blockEntity,
                                                        CallbackInfoReturnable<BlockEntity> cir) {
        if (blockEntity != null && blockEntity.getLevel() == null) blockEntity.setLevel(chunk.getLevel());
    }
}
