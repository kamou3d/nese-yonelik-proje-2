package com.irispca.model;

import java.util.List;

/**
 * Ön işlemeden (Z-score standardizasyonu) geçmiş Iris veri seti.
 */
public record PreprocessedDataset(
        double[][] rawFeatures,
        double[][] standardizedFeatures,
        double[] featureMeans,
        double[] featureStdDevs,
        List<String> labels,
        String[] featureNames
) {
    public int sampleCount() {
        return standardizedFeatures.length;
    }

    public int featureCount() {
        return standardizedFeatures.length > 0 ? standardizedFeatures[0].length : 0;
    }
}
