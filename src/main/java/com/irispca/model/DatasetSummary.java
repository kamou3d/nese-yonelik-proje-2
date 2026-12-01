package com.irispca.model;

import java.util.List;
import java.util.Map;

/**
 * Iris veri setinin kapsamını ve betimsel özetini tutar.
 */
public record DatasetSummary(
        int totalSamples,
        int featureCount,
        List<String> featureNames,
        Map<String, Long> classDistribution,
        int missingValueCount,
        List<FeatureStatistics> featureStatistics,
        Map<String, double[]> speciesFeatureMeans
) {
}
