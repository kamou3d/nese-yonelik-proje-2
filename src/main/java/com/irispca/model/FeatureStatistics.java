package com.irispca.model;

/**
 * Tek bir sayısal özniteliğin (feature) betimsel istatistiklerini tutar.
 */
public record FeatureStatistics(
        String featureName,
        double min,
        double max,
        double mean,
        double stdDev,
        double median,
        double q1,
        double q3
) {
}
