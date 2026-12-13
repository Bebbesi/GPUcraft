package com.oalgocraft.core.events;

import com.oalgocraft.core.OalgoCraft;
import com.oalgocraft.core.rules.RulesManager;
import com.oalgocraft.core.rules.StructureGate;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Per-player structure Age gate (ages.json "structures"). Structures generate for the whole world; a player whose Age
 * is below a structure's Age:
 * <ul>
 *   <li>is moved back out when found inside one of its pieces (checked every 10 ticks; "block_entry"),</li>
 *   <li>can't use, break or place blocks or use entities (chests, Lootr chests and minecarts, barrels, suspicious sand,
 *       spawners, item frames) inside its pieces ("block_interaction"),</li>
 *   <li>can't find it with /locate, eyes of ender, explorer maps or Explorer's Compass ("block_locate", see
 *       ChunkGeneratorLocateMixin and the Explorer's Compass mixins).</li>
 * </ul>
 * Piece bounding boxes are used, not the structure's whole box: a big jigsaw village or a ship's surroundings stay open.
 * Lootr gives every player their own loot, so a chest left alone until its Age is reached still has its loot.
 */
@EventBusSubscriber(modid = OalgoCraft.MOD_ID)
public final class StructureGateEvents {
    private static final int CHECK_INTERVAL = 10;
    private static final double SAFE_REUSE_SQ = 96.0 * 96.0;

    private record SafeSpot(ResourceKey<Level> dimension, Vec3 pos) {
    }

    /** Where each player last stood outside every structure locked to them (same dimension only). */
    private static final Map<UUID, SafeSpot> SAFE = new ConcurrentHashMap<>();

    private StructureGateEvents() {
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if ((player.tickCount + player.getId()) % CHECK_INTERVAL != 0) return;
        if (!StructureGate.rules().blockEntry()) return;
        int age = StructureGate.gateAge(player);
        if (!StructureGate.anyLockedFor(age)) return;
        ServerLevel level = player.serverLevel();
        StructureGate.Locked locked = StructureGate.lockedAt(level, player.blockPosition(), age);
        if (locked == null) {
            SAFE.put(player.getUUID(), new SafeSpot(level.dimension(), player.position()));
            return;
        }
        pushOut(player, level, locked, age);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        SAFE.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        SAFE.clear();
        StructureGate.clearCache();
    }

    // ------------------------------------------------------------------ interaction

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        StructureGate.Locked locked = interactionLock(player, event.getPos());
        if (locked == null) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.FAIL);
        notifyLocked(player, locked, false);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player)) return;
        StructureGate.Locked locked = interactionLock(player, event.getPos());
        if (locked == null) return;
        event.setCanceled(true);
        notifyLocked(player, locked, false);
    }

    /** Placing blocks inside (a hopper under a chest, a ladder through a wall) is refused too. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        StructureGate.Locked locked = interactionLock(player, event.getPos());
        if (locked == null) return;
        event.setCanceled(true);
        notifyLocked(player, locked, false);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        StructureGate.Locked locked = interactionLock(player, event.getTarget().blockPosition());
        if (locked == null) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.FAIL);
        notifyLocked(player, locked, false);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onEntityInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        StructureGate.Locked locked = interactionLock(player, event.getTarget().blockPosition());
        if (locked == null) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.FAIL);
        notifyLocked(player, locked, false);
    }

    /** Breaking chest minecarts, item frames or armor stands inside; fighting mobs (that wander out) stays allowed. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onAttack(AttackEntityEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Entity target = event.getTarget();
        if (target instanceof Mob || target instanceof net.minecraft.world.entity.player.Player) return;
        StructureGate.Locked locked = interactionLock(player, target.blockPosition());
        if (locked == null) return;
        event.setCanceled(true);
        notifyLocked(player, locked, false);
    }

    private static StructureGate.Locked interactionLock(ServerPlayer player, BlockPos pos) {
        if (!StructureGate.rules().blockInteraction()) return null;
        int age = StructureGate.gateAge(player);
        if (!StructureGate.anyLockedFor(age)) return null;
        return StructureGate.lockedAt(player.serverLevel(), pos, age);
    }

    // ------------------------------------------------------------------ entry

    private static void pushOut(ServerPlayer player, ServerLevel level, StructureGate.Locked locked, int age) {
        Vec3 target = null;
        SafeSpot safe = SAFE.get(player.getUUID());
        if (safe != null && safe.dimension() == level.dimension() && safe.pos().distanceToSqr(player.position()) < SAFE_REUSE_SQ
                && StructureGate.lockedAt(level, BlockPos.containing(safe.pos()), age) == null) {
            target = safe.pos();
        }
        if (target == null) target = outside(level, locked.start().getBoundingBox(), player.position());
        Entity mover = player.getRootVehicle();
        if (mover != player) {
            mover.teleportTo(target.x, target.y, target.z);
            mover.setDeltaMovement(Vec3.ZERO);
        } else {
            player.teleportTo(level, target.x, target.y, target.z, player.getYRot(), player.getXRot());
        }
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;
        player.resetFallDistance();
        notifyLocked(player, locked, true);
        OalgoCraft.LOG.debug("[oalgocraft] moved {} out of {} (Age {} > {})", player.getGameProfile().getName(), locked.id(), locked.age(), age);
    }

    /** Nearest point two blocks outside the structure's box, horizontally, standing on the surface. */
    private static Vec3 outside(ServerLevel level, BoundingBox box, Vec3 from) {
        double[][] candidates = {
                {box.minX() - 2.5, clamp(from.z, box.minZ(), box.maxZ())},
                {box.maxX() + 3.5, clamp(from.z, box.minZ(), box.maxZ())},
                {clamp(from.x, box.minX(), box.maxX()), box.minZ() - 2.5},
                {clamp(from.x, box.minX(), box.maxX()), box.maxZ() + 3.5}};
        double[] best = candidates[0];
        double bestD = Double.MAX_VALUE;
        for (double[] c : candidates) {
            double d = (c[0] - from.x) * (c[0] - from.x) + (c[1] - from.z) * (c[1] - from.z);
            if (d < bestD) {
                bestD = d;
                best = c;
            }
        }
        int bx = (int) Math.floor(best[0]), bz = (int) Math.floor(best[1]);
        level.getChunk(bx >> 4, bz >> 4);
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx, bz);
        if (y <= level.getMinBuildHeight() + 1) y = (int) Math.floor(from.y); // void below (End islands): keep the height
        return new Vec3(best[0], y, best[1]);
    }

    private static double clamp(double v, int min, int max) {
        return Math.max(min + 0.5, Math.min(max + 0.5, v));
    }

    private static void notifyLocked(ServerPlayer player, StructureGate.Locked locked, boolean entry) {
        long now = player.level().getGameTime();
        long previous = player.getPersistentData().getLong("oalgocraft_last_structure_notice");
        if (now - previous < 40 && now >= previous) return;
        player.getPersistentData().putLong("oalgocraft_last_structure_notice", now);
        String ageName = RulesManager.server().rules().ageName(locked.age());
        player.sendSystemMessage(Component.literal(entry
                ? "This place is sealed until the " + ageName + ". You cannot enter it yet."
                : "This place is sealed until the " + ageName + ". You cannot disturb it yet."));
    }
}
