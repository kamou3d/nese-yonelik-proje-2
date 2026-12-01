package com.irispca.model;

/**
 * Iris veri setindeki tek bir çiçek örneğini temsil eder.
 * Tüm uzunluk ve genişlik ölçümleri santimetre (cm) cinsindendir.
 */
public record IrisRecord(
        double sepalLength,
        double sepalWidth,
        double petalLength,
        double petalWidth,
        String species
) {
    public static final String[] FEATURE_NAMES = {
            "Sepal Length (cm)",
            "Sepal Width (cm)",
            "Petal Length (cm)",
            "Petal Width (cm)"
    };

    public double[] toFeatureArray() {
        return new double[]{sepalLength, sepalWidth, petalLength, petalWidth};
    }
}
