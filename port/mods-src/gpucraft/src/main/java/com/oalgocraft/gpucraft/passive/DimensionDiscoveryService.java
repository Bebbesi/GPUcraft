package com.oalgocraft.gpucraft.passive;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Automatically discovers loaded dimensions and classifies them by exploration state
 * using read-only Anvil {@code .mca} header scans.
 *
 * <ul>
 *   <li>{@link Tier#UNEXPLORED}: {@code regionFiles == 0 || existingChunks <= unexploredThreshold} -> priority {@code 10}.</li>
 *   <li>{@link Tier#PARTIAL}: {@code existingChunks < targetChunks} -> priority {@code 4}.</li>
 *   <li>{@link Tier#COMPLETE}: {@code existingChunks >= targetChunks} -> skipped.</li>
 *   <li>{@link Tier#EXCLUDED}: excluded by config blacklist/whitelist -> skipped.</li>
 * </ul>
 */
public final class DimensionDiscoveryService {
    public static final int PRIORITY_UNEXPLORED = 10;
    public static final int PRIORITY_PARTIAL = 4;

    public enum Tier {
        UNEXPLORED,
        PARTIAL,
        COMPLETE,
        EXCLUDED
    }

    public record DimensionInput(String dimensionId, Path regionDir, int targetRadiusBlocks) {}

    public record DiscoveredDimension(
            String dimensionId,
            Path regionDir,
            int targetRadiusBlocks,
            long targetChunks,
            int regionFileCount,
            long existingChunksOnDisk,
            Tier tier,
            int priority
    ) {}

    private final RegionBitmapIndex regionIndex;

    public DimensionDiscoveryService(RegionBitmapIndex regionIndex) {
        this.regionIndex = regionIndex;
    }

    public List<DiscoveredDimension> discover(
            List<DimensionInput> dimensions,
            int unexploredChunkThreshold,
            List<String> excludedPatterns,
            List<String> includedWhitelist
    ) {
        List<DiscoveredDimension> results = new ArrayList<>(dimensions.size());
        for (DimensionInput dim : dimensions) {
            int radiusChunks = (Math.max(16, dim.targetRadiusBlocks()) + 15) / 16;
            long diameter = 2L * radiusChunks + 1L;
            long targetChunks = diameter * diameter;

            if (isExcluded(dim.dimensionId(), excludedPatterns, includedWhitelist)) {
                results.add(new DiscoveredDimension(
                        dim.dimensionId(), dim.regionDir(), dim.targetRadiusBlocks(),
                        targetChunks, 0, 0L, Tier.EXCLUDED, 0));
                continue;
            }

            RegionBitmapIndex.RegionDirScan scan = regionIndex.scanRegionDirectory(dim.dimensionId(), dim.regionDir());
            Tier tier;
            int priority;
            if (scan.regionFileCount() == 0 || scan.existingChunkCount() <= unexploredChunkThreshold) {
                tier = Tier.UNEXPLORED;
                priority = PRIORITY_UNEXPLORED;
            } else if (scan.existingChunkCount() < targetChunks) {
                tier = Tier.PARTIAL;
                priority = PRIORITY_PARTIAL;
            } else {
                tier = Tier.COMPLETE;
                priority = 0;
            }

            results.add(new DiscoveredDimension(
                    dim.dimensionId(), dim.regionDir(), dim.targetRadiusBlocks(),
                    targetChunks, scan.regionFileCount(), scan.existingChunkCount(), tier, priority));
        }
        return results;
    }

    static boolean isExcluded(String dimId, List<String> excludedPatterns, List<String> includedWhitelist) {
        if (includedWhitelist != null && !includedWhitelist.isEmpty()) {
            boolean matched = false;
            for (String inc : includedWhitelist) {
                if (matchesPattern(dimId, inc)) {
                    matched = true;
                    break;
                }
            }
            if (!matched) {
                return true;
            }
        }
        if (excludedPatterns != null) {
            for (String exc : excludedPatterns) {
                if (matchesPattern(dimId, exc)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean matchesPattern(String dimId, String rule) {
        if (rule == null || rule.isBlank()) {
            return false;
        }
        if (rule.startsWith("regex:")) {
            try {
                return Pattern.compile(rule.substring("regex:".length())).matcher(dimId).matches();
            } catch (RuntimeException ignored) {
                return false;
            }
        }
        return dimId.equals(rule);
    }
}
