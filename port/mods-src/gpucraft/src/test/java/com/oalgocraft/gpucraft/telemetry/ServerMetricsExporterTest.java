package com.oalgocraft.gpucraft.telemetry;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ServerMetricsExporterTest {
    @Test
    void computesTpsAccuratelyFromMspt() {
        assertEquals(20.0, ServerMetricsExporter.computeTpsFromMspt(0.0), 1e-6);
        assertEquals(20.0, ServerMetricsExporter.computeTpsFromMspt(4.5), 1e-6);
        assertEquals(20.0, ServerMetricsExporter.computeTpsFromMspt(50.0), 1e-6);
        assertEquals(10.0, ServerMetricsExporter.computeTpsFromMspt(100.0), 1e-6);
        assertEquals(5.0, ServerMetricsExporter.computeTpsFromMspt(200.0), 1e-6);
    }

    @Test
    void writesAtomicJsonWithPlayerTelemetryAndDeletesOnShutdown(@TempDir Path tempDir) throws Exception {
        ServerMetricsExporter exporter = new ServerMetricsExporter();
        exporter.startWithDirectory(tempDir);

        ServerMetricsExporter.PlayerSnapshot p = new ServerMetricsExporter.PlayerSnapshot(
                "OalgoFly",
                "00000000-0000-0000-0000-000000000001",
                23,
                "minecraft:overworld",
                "survival",
                20.0F,
                20.0F,
                20,
                7,
                12,
                64,
                -34,
                true
        );
        ServerMetricsExporter.MetricsSnapshot snap = new ServerMetricsExporter.MetricsSnapshot(
                1,
                System.currentTimeMillis(),
                120L,
                20.0,
                3.45,
                1,
                20,
                0,
                72,
                0,
                100L,
                250L,
                0L,
                500000L,
                List.of(p)
        );
        exporter.scheduleWrite(snap);

        Path target = tempDir.resolve(ServerMetricsExporter.METRICS_FILENAME);
        long deadline = System.currentTimeMillis() + 3000L;
        while (!Files.exists(target) && System.currentTimeMillis() < deadline) {
            Thread.sleep(20L);
        }
        assertTrue(Files.exists(target), ".oalgo-metrics.json must be created asynchronously");

        String raw = Files.readString(target, StandardCharsets.UTF_8);
        JsonObject root = JsonParser.parseString(raw).getAsJsonObject();
        assertEquals(1, root.get("schemaVersion").getAsInt());
        assertEquals(20.0, root.get("tps").getAsDouble(), 1e-4);
        assertEquals(3.45, root.get("mspt").getAsDouble(), 1e-4);
        assertEquals(1, root.get("onlinePlayers").getAsInt());
        assertEquals(72, root.get("spawnY").getAsInt());
        JsonArray players = root.getAsJsonArray("players");
        assertEquals(1, players.size());
        JsonObject pj = players.get(0).getAsJsonObject();
        assertEquals("OalgoFly", pj.get("name").getAsString());
        assertEquals(23, pj.get("pingMs").getAsInt());
        assertEquals("minecraft:overworld", pj.get("dimension").getAsString());
        assertEquals(7, pj.get("xpLevel").getAsInt());
        assertTrue(pj.get("op").getAsBoolean());

        exporter.shutdown();
        assertFalse(Files.exists(target), ".oalgo-metrics.json must be removed on clean shutdown");
    }
}
