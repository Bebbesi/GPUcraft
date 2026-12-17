# Repurposed Structures - NeoForge (`repurposed-structures-forge`)

- **Upstream MC:** `26.3` (`TelepathicGrunt/RepurposedStructures`, branch `26.3`)
- **Target MC:** `26.4` / NeoForge `26.4.0.32-beta` / JDK 25 / Gradle `9.9.4` / ModDevGradle `2.0.150`
- **License:** `LGPL-3.0-only`
- **Static GL/GLFW scan:** **0 hits**
- **Status:** **QUARANTINED (MC 26.4 worldgen `createReferences` deadlock)**

## Wave 10 Diagnosis (`repurposed_structures-7.8.5+26.4-neoforge.jar`, JDK 26)

Reproduced cleanly in isolation (`server-w10-fix`, world `w10_rs_diag`, log `_build/logs/w10_repurposed_diag.log`).

### Exact Stacktrace
```text
[02:10:46] [Server thread/INFO] [minecraft/LoggingLevelLoadListener]: Selecting global world spawn...
[02:10:53] [Worker-Main-4/ERROR] [minecraft/Util]: Caught exception in thread Thread[#83,Worker-Main-4,5,main]
net.minecraft.ReportedException: Exception generating new chunk
	at TRANSFORMER/minecraft@26.4/net.minecraft.server.level.ChunkMap.applyStep(ChunkMap.java:643) ~[minecraft-server-patched-26.4.0.32-beta.jar:?] {neoforge:access_transformer}
	at TRANSFORMER/minecraft@26.4/net.minecraft.server.level.GenerationChunkHolder.applyStep(GenerationChunkHolder.java:68) ~[minecraft-server-patched-26.4.0.32-beta.jar:?] {}
	at TRANSFORMER/minecraft@26.4/net.minecraft.server.level.ChunkGenerationTask.scheduleChunkInLayer(ChunkGenerationTask.java:142) ~[minecraft-server-patched-26.4.0.32-beta.jar:?] {}
	at TRANSFORMER/minecraft@26.4/net.minecraft.server.level.ChunkGenerationTask.scheduleLayer(ChunkGenerationTask.java:121) ~[minecraft-server-patched-26.4.0.32-beta.jar:?] {}
	at TRANSFORMER/minecraft@26.4/net.minecraft.server.level.ChunkGenerationTask.scheduleNextLayer(ChunkGenerationTask.java:68) ~[minecraft-server-patched-26.4.0.32-beta.jar:?] {}
	at TRANSFORMER/minecraft@26.4/net.minecraft.server.level.ChunkGenerationTask.runUntilWait(ChunkGenerationTask.java:53) ~[minecraft-server-patched-26.4.0.32-beta.jar:?] {}
	at TRANSFORMER/minecraft@26.4/net.minecraft.server.level.ChunkMap.lambda$runGenerationTask$0(ChunkMap.java:657) ~[minecraft-server-patched-26.4.0.32-beta.jar:?] {neoforge:access_transformer}
	at TRANSFORMER/minecraft@26.4/net.minecraft.server.level.ChunkTaskDispatcher.lambda$scheduleForExecution$1(ChunkTaskDispatcher.java:92) ~[minecraft-server-patched-26.4.0.32-beta.jar:?] {}
	at TRANSFORMER/minecraft@26.4/net.minecraft.util.thread.TaskScheduler.lambda$scheduleWithResult$0(TaskScheduler.java:20) ~[minecraft-server-patched-26.4.0.32-beta.jar:?] {}
	at TRANSFORMER/minecraft@26.4/net.minecraft.util.Util.runNamed(Util.java:338) ~[minecraft-server-patched-26.4.0.32-beta.jar:?] {}
	at TRANSFORMER/minecraft@26.4/net.minecraft.util.thread.AbstractConsecutiveExecutor.pollTask(AbstractConsecutiveExecutor.java:49) ~[minecraft-server-patched-26.4.0.32-beta.jar:?] {}
	at TRANSFORMER/minecraft@26.4/net.minecraft.util.thread.AbstractConsecutiveExecutor.run(AbstractConsecutiveExecutor.java:56) ~[minecraft-server-patched-26.4.0.32-beta.jar:?] {}
	at java.base/java.util.concurrent.ForkJoinTask$RunnableExecuteAction.compute(ForkJoinTask.java:1753) ~[?:?] {}
	at java.base/java.util.concurrent.ForkJoinTask$RunnableExecuteAction.compute(ForkJoinTask.java:1745) ~[?:?] {}
	at java.base/java.util.concurrent.ForkJoinTask$InterruptibleTask.exec(ForkJoinTask.java:1662) [?:?] {}
	at java.base/java.util.concurrent.ForkJoinTask.doExec(ForkJoinTask.java:511) [?:?] {}
	at java.base/java.util.concurrent.ForkJoinPool$WorkQueue.topLevelExec(ForkJoinPool.java:1450) [?:?] {}
	at java.base/java.util.concurrent.ForkJoinPool.runWorker(ForkJoinPool.java:2019) [?:?] {}
	at java.base/java.util.concurrent.ForkJoinWorkerThread.run(ForkJoinWorkerThread.java:187) [?:?] {}
Caused by: java.lang.IllegalStateException: Requested chunk unavailable during world generation
	at TRANSFORMER/minecraft@26.4/net.minecraft.server.level.WorldGenRegion.getChunk(WorldGenRegion.java:140) ~[minecraft-server-patched-26.4.0.32-beta.jar:?] {neoforge:mixin[APP:repurposed_structures-common.mixins.json:level.WorldGenRegionMixin from mod repurposed_structures]}
	at TRANSFORMER/minecraft@26.4/net.minecraft.world.level.LevelReader.getChunk(LevelReader.java:139) ~[minecraft-server-patched-26.4.0.32-beta.jar:?] {}
	at TRANSFORMER/minecraft@26.4/net.minecraft.server.level.WorldGenRegion.getChunk(WorldGenRegion.java:121) ~[minecraft-server-patched-26.4.0.32-beta.jar:?] {neoforge:mixin[APP:repurposed_structures-common.mixins.json:level.WorldGenRegionMixin from mod repurposed_structures]}
	at TRANSFORMER/minecraft@26.4/net.minecraft.world.level.chunk.ChunkGenerator.createReferences(ChunkGenerator.java:588) ~[minecraft-server-patched-26.4.0.32-beta.jar:?] {neoforge:mixin[APP:oalgocraft.mixins.json:ChunkGeneratorLocateMixin from mod oalgocraft]}
	at TRANSFORMER/minecraft@26.4/net.minecraft.world.level.chunk.status.ChunkStatusTasks.generateStructureReferences(ChunkStatusTasks.java:86) ~[minecraft-server-patched-26.4.0.32-beta.jar:?] {}
	at TRANSFORMER/minecraft@26.4/net.minecraft.world.level.chunk.status.ChunkStep.apply(ChunkStep.java:30) ~[minecraft-server-patched-26.4.0.32-beta.jar:?] {}
	at TRANSFORMER/minecraft@26.4/net.minecraft.server.level.ChunkMap.applyStep(ChunkMap.java:633) ~[minecraft-server-patched-26.4.0.32-beta.jar:?] {neoforge:access_transformer}
	... 18 more
```

### Root Cause Analysis
- **`repurposed_structures-common.mixins.json:level.WorldGenRegionMixin` is NOT the cause**: it only wraps `warnIfReadOutsideWriteZone` inside `getBlockState(BlockPos)` and `getFluidState(BlockPos)` to silence MC-308792 logspam. It does not touch `getChunk(...)`.
- The crash occurs in vanilla `ChunkGenerator.createReferences(ChunkGenerator.java:588)` calling `WorldGenRegion.getChunk(...)` during `ChunkStatusTasks.generateStructureReferences`, which throws `IllegalStateException: Requested chunk unavailable during world generation`.
- Same MC `26.4.0.32-beta` worldgen `STRUCTURE_REFERENCES` chunk-availability issue affecting `formations*` and `dungeons-and-taverns*`. Leave quarantined pending upstream NeoForge 26.4 / Repurposed Structures 26.4 fix (or a pack-wide `ChunkGenerator.createReferences` bounds patch).

## Wave 31 `NoiseColumn.SOLID` Fix (`repurposed_structures-7.8.5+26.4-neoforge.jar`)

- **Fix**: Rebuilt W30 `repurposed_structures-7.8.5+26.4-neoforge.jar` in `port-src-lan/projects/repurposed-structures` (`LGPL-3.0-only`) with `GeneralUtils.getNoiseColumnBlock(NoiseColumn, int)` returning `Blocks.STONE.defaultBlockState()` when `column.getBlock(y) == NoiseColumn.SOLID` (`null`), and routed all 10 `NoiseColumn.getBlock` call sites across `GeneralUtils` (`6`), `CityNetherStructure` (`1`), `GenericJigsawStructure` (`1`), `MineshaftEndStructure` (`1`), and `ShipwreckNetherStructure` (`1`) through it.
- **Verification**: `6437/6437` jar entry parity vs W30 `repurposed_structures-7.8.5+26.4-neoforge.jar`, `javap` verified single `NoiseColumn.SOLID`-guarded caller in `GeneralUtils.class`, and `scan_gl.py` passed (`GL_SCAN=0/0/0/0/0 GL11=0`).
