package com.ancientbuilders.civilization;

/**
 * Immutable, Minecraft-independent summary of a settlement's surveyed physical infrastructure.
 * Physical container contents are observations only; they are never implicitly credited to the
 * abstract logistics ledger. This separation prevents a chest from being counted twice.
 */
public record SettlementInfrastructureMetrics(
        int farmTiles,
        int growingCrops,
        int matureCrops,
        int workstations,
        int forgeSites,
        int archiveSites,
        int storageContainers,
        int storedFood,
        int storedTimber,
        int storedStone,
        int storedMetal,
        int storedArcane) {

    public SettlementInfrastructureMetrics {
        farmTiles = clamp(farmTiles, 0, 512);
        growingCrops = clamp(growingCrops, 0, 512);
        matureCrops = clamp(matureCrops, 0, growingCrops);
        workstations = clamp(workstations, 0, 128);
        forgeSites = clamp(forgeSites, 0, workstations);
        archiveSites = clamp(archiveSites, 0, workstations);
        storageContainers = clamp(storageContainers, 0, 64);
        storedFood = clamp(storedFood, 0, 4_096);
        storedTimber = clamp(storedTimber, 0, 4_096);
        storedStone = clamp(storedStone, 0, 4_096);
        storedMetal = clamp(storedMetal, 0, 4_096);
        storedArcane = clamp(storedArcane, 0, 4_096);
    }

    /**
     * Returns a bounded production modifier (45–120%). A settlement without a surveyed
     * field/facility should not be treated as a fully operational producer site.
     */
    public int productionFactor(String resource) {
        return switch (resource == null ? "" : resource) {
            case "food" -> clamp(55 + farmTiles * 30 / 80
                    + growingCrops * 18 / 80 + matureCrops * 10 / 80, 45, 120);
            case "timber" -> clamp(65 + Math.min(8, workstations) * 5
                    + Math.min(6, storageContainers) * 2, 50, 115);
            case "stone" -> clamp(55 + Math.min(4, forgeSites) * 12
                    + Math.min(8, workstations) * 4, 45, 115);
            case "metal" -> clamp(50 + Math.min(3, forgeSites) * 18
                    + Math.min(8, workstations) * 4, 40, 115);
            case "arcane" -> clamp(55 + Math.min(3, archiveSites) * 15
                    + Math.min(3, workstations) * 3, 45, 110);
            default -> 100;
        };
    }

    public int stored(String resource) {
        return switch (resource == null ? "" : resource) {
            case "food" -> storedFood;
            case "timber" -> storedTimber;
            case "stone" -> storedStone;
            case "metal" -> storedMetal;
            case "arcane" -> storedArcane;
            default -> 0;
        };
    }

    public static int scaleProduction(int base, int factorPercent) {
        int boundedBase = clamp(base, 0, 10_000);
        int boundedFactor = clamp(factorPercent, 0, 200);
        return clamp((boundedBase * boundedFactor + 50) / 100, 0, 10_000);
    }

    public static int averageFactor(Iterable<SettlementInfrastructureMetrics> metrics, String resource) {
        long total = 0L;
        int count = 0;
        for (SettlementInfrastructureMetrics metric : metrics) {
            if (metric == null) continue;
            total += metric.productionFactor(resource);
            count++;
        }
        return count == 0 ? 100 : clamp((int) ((total + count / 2L) / count), 45, 120);
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
