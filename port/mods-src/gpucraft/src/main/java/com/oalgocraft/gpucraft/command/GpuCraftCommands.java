package com.oalgocraft.gpucraft.command;

import com.oalgocraft.gpucraft.GpuCraft;
import com.oalgocraft.gpucraft.gpu.CudaNative;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;

public final class GpuCraftCommands {
    private GpuCraftCommands() {}

    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("gpucraft")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("pregen")
                        .then(Commands.literal("start-all")
                                .then(Commands.argument("radiusBlocks", IntegerArgumentType.integer(16, 32768))
                                        .executes(context -> {
                                            int radius = IntegerArgumentType.getInteger(context, "radiusBlocks");
                                            int started = GpuCraft.PREGEN.startAll(context.getSource().getServer(), radius);
                                            context.getSource().sendSuccess(
                                                    () -> Component.literal("GPUCraft started " + started
                                                            + " dimension job(s), radius " + radius + " blocks."),
                                                    false);
                                            return started;
                                        })))
                        .then(Commands.literal("start")
                                .then(Commands.argument("dimension", StringArgumentType.word())
                                        .then(Commands.argument("radiusBlocks", IntegerArgumentType.integer(16, 32768))
                                                .executes(context -> {
                                                    String dimensionId = StringArgumentType.getString(context, "dimension");
                                                    int radius = IntegerArgumentType.getInteger(context, "radiusBlocks");
                                                    ServerLevel level = findLevel(context.getSource().getServer(), dimensionId);
                                                    if (level == null) {
                                                        context.getSource().sendFailure(Component.literal(
                                                                "Dimension not found or not loaded: " + dimensionId));
                                                        return 0;
                                                    }
                                                    boolean started = GpuCraft.PREGEN.start(level, radius);
                                                    context.getSource().sendSuccess(
                                                            () -> Component.literal(started
                                                                    ? "GPUCraft started " + dimensionId + " with radius " + radius + " blocks."
                                                                    : "A pre-generation job is already active for " + dimensionId + "."),
                                                            false);
                                                    return started ? 1 : 0;
                                                }))))
                        .then(Commands.literal("stop-all")
                                .executes(context -> {
                                    int stopped = GpuCraft.PREGEN.stopAll();
                                    context.getSource().sendSuccess(
                                            () -> Component.literal("Stopped " + stopped + " GPUCraft job(s)."),
                                            false);
                                    return stopped;
                                }))
                        .then(Commands.literal("stop")
                                .then(Commands.argument("dimension", StringArgumentType.word())
                                        .executes(context -> {
                                            String dimensionId = StringArgumentType.getString(context, "dimension");
                                            boolean stopped = GpuCraft.PREGEN.stop(dimensionId);
                                            context.getSource().sendSuccess(
                                                    () -> Component.literal(stopped
                                                            ? "Stopped GPUCraft job for " + dimensionId + "."
                                                            : "No active GPUCraft job for " + dimensionId + "."),
                                                    false);
                                            return stopped ? 1 : 0;
                                        }))))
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
                            return 1;
                        })));
    }

    private static ServerLevel findLevel(net.minecraft.server.MinecraftServer server, String dimensionId) {
        for (ServerLevel level : server.getAllLevels()) {
            if (level.dimension().location().toString().equals(dimensionId)) {
                return level;
            }
        }
        return null;
    }
}
