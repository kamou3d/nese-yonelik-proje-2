package com.irispca.service;

import com.irispca.annotation.HandleErrors;
import com.irispca.annotation.LogExecution;
import com.irispca.annotation.MeasurePerformance;
import com.irispca.annotation.ValidateData;
import com.irispca.model.DatasetSummary;
import com.irispca.model.FeatureStatistics;
import com.irispca.model.IrisRecord;
import org.apache.commons.math3.stat.descriptive.DescriptiveStatistics;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Iris veri setinin hangi verileri kapsadığını, sınıf dağılımını ve
 * öznitelik bazlı betimsel istatistiklerini analiz eder.
 */
@Service
public class DatasetExplorationService {

    @LogExecution(step = "Veri Seti Kapsamı ve İstatistiksel Keşif")
    @MeasurePerformance(operation = "DatasetExploration.analyzeDataset")
    @ValidateData
    @HandleErrors(context = "Veri seti keşif analizi")
    public DatasetSummary analyzeDataset(List<IrisRecord> records) {
        int n = records.size();
        int featureCount = IrisRecord.FEATURE_NAMES.length;

        Map<String, Long> classDistribution = records.stream()
                .collect(Collectors.groupingBy(
                        IrisRecord::species,
                        LinkedHashMap::new,
                        Collectors.counting()
                ));

        int missingCount = 0;
        List<FeatureStatistics> statsList = new ArrayList<>();

        for (int f = 0; f < featureCount; f++) {
            DescriptiveStatistics ds = new DescriptiveStatistics();
            for (IrisRecord r : records) {
                double val = r.toFeatureArray()[f];
                if (Double.isNaN(val) || Double.isInfinite(val)) {
                    missingCount++;
                } else {
                    ds.addValue(val);
                }
            }
            statsList.add(new FeatureStatistics(
                    IrisRecord.FEATURE_NAMES[f],
                    ds.getMin(),
                    ds.getMax(),
                    ds.getMean(),
                    ds.getStandardDeviation(),
                    ds.getPercentile(50),
                    ds.getPercentile(25),
                    ds.getPercentile(75)
            ));
        }

        Map<String, double[]> speciesMeans = new LinkedHashMap<>();
        for (String species : classDistribution.keySet()) {
            List<IrisRecord> subset = records.stream()
                    .filter(r -> r.species().equals(species))
                    .toList();
            double[] means = new double[featureCount];
            for (int f = 0; f < featureCount; f++) {
                final int idx = f;
                means[f] = subset.stream().mapToDouble(r -> r.toFeatureArray()[idx]).average().orElse(0.0);
            }
            speciesMeans.put(species, means);
        }

        return new DatasetSummary(
                n,
                featureCount,
                Arrays.asList(IrisRecord.FEATURE_NAMES),
                classDistribution,
                missingCount,
                statsList,
                speciesMeans
        );
    }

    public String formatSummaryReport(DatasetSummary summary) {
        StringBuilder sb = new StringBuilder();
        String line = "=".repeat(96);
        sb.append("\n").append(line).append("\n");
        sb.append("                     IRIS VERİ SETİ KAPSAMI VE BETİMSEL ÖZETİ\n");
        sb.append(line).append("\n");
        sb.append(String.format("Toplam Örnek Sayısı : %d%n", summary.totalSamples()));
        sb.append(String.format("Öznitelik Sayısı    : %d (%s)%n",
                summary.featureCount(), String.join(", ", summary.featureNames())));
        sb.append(String.format("Eksik/Geçersiz Veri : %d%n", summary.missingValueCount()));
        sb.append("Sınıf Dağılımı      : ");
        summary.classDistribution().forEach((k, v) -> sb.append(k).append("=").append(v).append("  "));
        sb.append("\n\n");

        sb.append(String.format(Locale.US, "%-20s | %7s | %7s | %7s | %7s | %7s | %7s | %7s%n",
                "Öznitelik", "Min", "Q1", "Medyan", "Ort", "Q3", "Maks", "StdSap"));
        sb.append("-".repeat(96)).append("\n");
        for (FeatureStatistics fs : summary.featureStatistics()) {
            sb.append(String.format(Locale.US, "%-20s | %7.2f | %7.2f | %7.2f | %7.2f | %7.2f | %7.2f | %7.3f%n",
                    fs.featureName(), fs.min(), fs.q1(), fs.median(), fs.mean(), fs.q3(), fs.max(), fs.stdDev()));
        }

        sb.append("\nTürlere Göre Ortalama Ölçümler (cm):\n");
        sb.append(String.format(Locale.US, "%-18s | %12s | %12s | %12s | %12s%n",
                "Tür", "Sepal Len", "Sepal Wid", "Petal Len", "Petal Wid"));
        sb.append("-".repeat(78)).append("\n");
        summary.speciesFeatureMeans().forEach((species, means) ->
                sb.append(String.format(Locale.US, "%-18s | %12.2f | %12.2f | %12.2f | %12.2f%n",
                        species, means[0], means[1], means[2], means[3])));
        sb.append(line).append("\n");
        return sb.toString();
    }
}
