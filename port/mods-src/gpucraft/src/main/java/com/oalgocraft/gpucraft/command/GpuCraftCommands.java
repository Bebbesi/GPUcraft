package com.oalgocraft.gpucraft.command;

import com.oalgocraft.gpucraft.GpuCraft;
import com.oalgocraft.gpucraft.gpu.CudaNative;
import com.oalgocraft.gpucraft.gpu.CudaTerrainEngine;
import com.oalgocraft.gpucraft.pregen.PregenConfig;
import com.oalgocraft.gpucraft.pregen.PregenJob;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.DoubleArgument;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.PermissionProviderCheck;
import net.minecraft.server.permissions.Permissions;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

public final class GpuCraftCommands {
    private static final PermissionProviderCheck<CommandSourceStack> GAMEMASTER =
            Commands.hasPermission(new PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER));

    private GpuCraftCommands() {}

    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("gpucraft")
                .requires(GAMEMASTER)
                .then(Commands.literal("pregen")
                        .then(Commands.literal("start-all")
                                .then(Commands.argument("radiusBlocks", IntegerArgument.integer(PregenJob.MIN_RADIUS_BLOCKS, PregenJob.MAX_RADIUS_BLOCKS))
                                        .executes(context -> {
                                            int radius = IntegerArgument.getInteger(context, "radiusBlocks");
                                            int started = GpuCraft.PREGEN.startAll(context.getSource().getServer(), radius);
                                            context.getSource().sendSuccess(
                                                    () -> Component.literal("GPUCraft started " + started
                                                            + " dimension job(s), radius " + radius + " blocks."),
                                                    false);
                                            return started;
                                        })))
                        .then(Commands.literal("start")
                                .then(Commands.argument("dimension", IdentifierArgument.id())
                                        .then(Commands.argument("radiusBlocks", IntegerArgument.integer(PregenJob.MIN_RADIUS_BLOCKS, PregenJob.MAX_RADIUS_BLOCKS))
                                                .executes(context -> startSingle(
                                                        context.getSource(),
                                                        IdentifierArgument.getId(context, "dimension").toString(),
                                                        IntegerArgument.getInteger(context, "radiusBlocks"),
                                                        PregenJob.MIN_PRIORITY))
                                                .then(Commands.argument("priority", IntegerArgument.integer(PregenJob.MIN_PRIORITY, PregenJob.MAX_PRIORITY))
                                                        .executes(context -> startSingle(
                                                                context.getSource(),
                                                                IdentifierArgument.getId(context, "dimension").toString(),
                                                                IntegerArgument.getInteger(context, "radiusBlocks"),
                                                                IntegerArgument.getInteger(context, "priority")))))))
                        .then(Commands.literal("stop-all")
                                .executes(context -> {
                                    int stopped = GpuCraft.PREGEN.stopAll();
                                    context.getSource().sendSuccess(
                                            () -> Component.literal("Stopped " + stopped + " GPUCraft job(s)."),
                                            false);
                                    return stopped;
                                }))
                        .then(Commands.literal("stop")
                                .then(Commands.argument("dimension", IdentifierArgument.id())
                                        .executes(context -> {
                                            String dimensionId = IdentifierArgument.getId(context, "dimension").toString();
                                            boolean stopped = GpuCraft.PREGEN.stop(dimensionId);
                                            context.getSource().sendSuccess(
                                                    () -> Component.literal(stopped
                                                            ? "Stopped GPUCraft job for " + dimensionId + "."
                                                            : "No active GPUCraft job for " + dimensionId + "."),
                                                    false);
                                            return stopped ? 1 : 0;
                                        })))
                        .then(Commands.literal("pause")
                                .executes(context -> {
                                    GpuCraft.PREGEN.pause();
                                    context.getSource().sendSuccess(
                                            () -> Component.literal("GPUCraft pre-generation paused."),
                                            false);
                                    return 1;
                                }))
                        .then(Commands.literal("resume")
                                .executes(context -> {
                                    GpuCraft.PREGEN.resume();
                                    context.getSource().sendSuccess(
                                            () -> Component.literal("GPUCraft pre-generation resumed."),
                                            false);
                                    return 1;
                                }))
                        .then(Commands.literal("config")
                                .then(Commands.argument("maxInFlight", IntegerArgument.integer(1, 64))
                                        .then(Commands.argument("perDim", IntegerArgument.integer(1, 16))
                                                .then(Commands.argument("dispatchesPerTick", IntegerArgument.integer(1, 32))
                                                        .then(Commands.argument("throttleMspt", DoubleArgument.doubleArg(1.0, 200.0))
                                                                .then(Commands.argument("pauseMspt", DoubleArgument.doubleArg(1.0, 250.0))
                                                                        .executes(context -> {
                                                                            int maxInFlight = IntegerArgument.getInteger(context, "maxInFlight");
                                                                            int perDim = IntegerArgument.getInteger(context, "perDim");
                                                                            int dispatches = IntegerArgument.getInteger(context, "dispatchesPerTick");
                                                                            double throttleMs = DoubleArgument.getDouble(context, "throttleMspt");
                                                                            double pauseMs = DoubleArgument.getDouble(context, "pauseMspt");
                                                                            if (pauseMs < throttleMs) {
                                                                                context.getSource().sendFailure(Component.literal("pauseMspt must be >= throttleMspt."));
                                                                                return 0;
                                                                            }
                                                                            GpuCraft.PREGEN.configure(PregenConfig.ofMspt(
                                                                                    maxInFlight, perDim, dispatches, throttleMs, pauseMs));
                                                                            context.getSource().sendSuccess(
                                                                                    () -> Component.literal("GPUCraft scheduler config updated."),
                                                                                    false);
                                                                            return 1;
                                                                        }))))))))
                .then(Commands.literal("status")
                        .executes(context -> {
                            for (String line : GpuCraft.PREGEN.statusLines()) {
                                context.getSource().sendSuccess(() -> Component.literal(line), false);
                            }
                            return 1;
                        }))
                .then(Commands.literal("gpu")
                        .executes(context -> {
                            String status = CudaNative.probe();
                            context.getSource().sendSuccess(() -> Component.literal("GPUCraft CUDA: " + status), false);
                            context.getSource().sendSuccess(() -> Component.literal(GpuCraft.TERRAIN_ENGINE.statusLine()), false);
                            return 1;
                        })
                        .then(Commands.literal("smoke")
                                .executes(context -> {
                                    String result = CudaNative.runKernelSmokeTest();
                                    context.getSource().sendSuccess(() -> Component.literal("GPUCraft CUDA smoke: " + result), false);
                                    return 1;
                                }))
                        .then(Commands.literal("verify")
                                .executes(context -> {
                                    CudaTerrainEngine.ParityReport report = GpuCraft.TERRAIN_ENGINE.verifyParity();
                                    context.getSource().sendSuccess(
                                            () -> Component.literal("GPUCraft parity: " + report.summary()),
                                            false);
                                    return report.cpuRefExact() ? 1 : 0;
                                }))
                        .then(Commands.literal("bench")
                                .executes(context -> {
                                    String summary = GpuCraft.TERRAIN_ENGINE.benchmark(8);
                                    context.getSource().sendSuccess(() -> Component.literal("GPUCraft " + summary), false);
                                    return 1;
                                })
                                .then(Commands.argument("chunks", IntegerArgument.integer(1, 64))
                                        .executes(context -> {
                                            int chunks = IntegerArgument.getInteger(context, "chunks");
                                            String summary = GpuCraft.TERRAIN_ENGINE.benchmark(chunks);
                                            context.getSource().sendSuccess(() -> Component.literal("GPUCraft " + summary), false);
                                            return 1;
                                        })))
                        .then(Commands.literal("threshold")
                                .then(Commands.argument("minCells", IntegerArgument.integer(1, 1_048_576))
                                        .executes(context -> {
                                            int minCells = IntegerArgument.getInteger(context, "minCells");
                                            GpuCraft.TERRAIN_ENGINE.setMinVolumeCells(minCells);
                                            context.getSource().sendSuccess(
                                                    () -> Component.literal("GPUCraft min batch threshold set to " + minCells + " cells."),
                                                    false);
                                            return 1;
                                        })))
                        .then(Commands.literal("mode")
                                .then(Commands.literal("auto")
                                        .executes(context -> {
                                            GpuCraft.TERRAIN_ENGINE.setMode(CudaTerrainEngine.Mode.AUTO);
                                            context.getSource().sendSuccess(() -> Component.literal("GPUCraft terrain mode set to AUTO."), false);
                                            return 1;
                                        }))
                                .then(Commands.literal("cpu")
                                        .executes(context -> {
                                            GpuCraft.TERRAIN_ENGINE.setMode(CudaTerrainEngine.Mode.CPU_ONLY);
                                            context.getSource().sendSuccess(() -> Component.literal("GPUCraft terrain mode set to CPU_ONLY."), false);
                                            return 1;
                                        })))));
    }

    private static int startSingle(CommandSourceStack source, String dimensionId, int radius, int priority) {
        ServerLevel level = findLevel(source.getServer(), dimensionId);
        if (level == null) {
            source.sendFailure(Component.literal("Dimension not found or not loaded: " + dimensionId));
            return 0;
        }
        boolean started = GpuCraft.PREGEN.start(level, radius, priority);
        source.sendSuccess(
                () -> Component.literal(started
                        ? "GPUCraft started " + dimensionId + " with radius " + radius + " blocks (priority " + priority + ")."
                        : "A pre-generation job is already active for " + dimensionId + "."),
                false);
        return started ? 1 : 0;
    }

    private static ServerLevel findLevel(net.minecraft.server.MinecraftServer server, String dimensionId) {
        for (ServerLevel level : server.getAllLevels()) {
            if (level.dimension().identifier().toString().equals(dimensionId)) {
                return level;
            }
        }
        return null;
    }
}
