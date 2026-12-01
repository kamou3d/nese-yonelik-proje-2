package com.irispca.model;

import java.util.List;

/**
 * Temel Bileşenler Analizi (PCA) sonuçlarını kapsayan veri modeli.
 */
public record PcaResult(
        int numComponents,
        double[][] projectedData,
        double[][] covarianceMatrix,
        double[] eigenvalues,
        double[][] eigenvectors,
        double[] explainedVarianceRatio,
        double[] cumulativeVarianceRatio,
        List<String> labels,
        String[] featureNames
) {
    public double totalExplainedVarianceForSelectedComponents() {
        if (numComponents <= 0 || numComponents > cumulativeVarianceRatio.length) {
            return 0.0;
        }
        return cumulativeVarianceRatio[numComponents - 1];
    }
}
