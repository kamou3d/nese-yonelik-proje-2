package com.irispca.service;

import com.irispca.annotation.HandleErrors;
import com.irispca.annotation.LogExecution;
import com.irispca.annotation.MeasurePerformance;
import com.irispca.annotation.ValidateData;
import com.irispca.exception.PcaComputationException;
import com.irispca.model.IrisRecord;
import com.irispca.model.PreprocessedDataset;
import org.apache.commons.math3.stat.descriptive.moment.Mean;
import org.apache.commons.math3.stat.descriptive.moment.StandardDeviation;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Iris veri seti üzerinde ön işleme (matris dönüşümü ve Z-score standardizasyonu) uygular.
 * PCA ölçek duyarlı olduğundan her öznitelik ortalama=0, standart sapma=1 olacak şekilde ölçeklenir.
 */
@Service
public class DataPreprocessingService {

    @LogExecution(step = "Veri Ön İşleme (Z-Score Standardizasyonu)")
    @MeasurePerformance(operation = "DataPreprocessing.standardize")
    @ValidateData
    @HandleErrors(context = "Veri ön işleme")
    public PreprocessedDataset standardize(List<IrisRecord> records) {
        int n = records.size();
        int p = IrisRecord.FEATURE_NAMES.length;

        double[][] raw = new double[n][p];
        List<String> labels = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            raw[i] = records.get(i).toFeatureArray();
            labels.add(records.get(i).species());
        }

        double[] means = new double[p];
        double[] stds = new double[p];
        Mean meanCalc = new Mean();
        StandardDeviation stdCalc = new StandardDeviation(true); // örneklem std (N-1)

        for (int j = 0; j < p; j++) {
            double[] col = new double[n];
            for (int i = 0; i < n; i++) {
                col[i] = raw[i][j];
            }
            means[j] = meanCalc.evaluate(col);
            stds[j] = stdCalc.evaluate(col);
            if (stds[j] == 0.0) {
                throw new PcaComputationException(
                        "Öznitelik standart sapması sıfır, standardizasyon yapılamaz: " + IrisRecord.FEATURE_NAMES[j]);
            }
        }

        double[][] standardized = new double[n][p];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < p; j++) {
                standardized[i][j] = (raw[i][j] - means[j]) / stds[j];
            }
        }

        return new PreprocessedDataset(
                raw,
                standardized,
                means,
                stds,
                labels,
                IrisRecord.FEATURE_NAMES.clone()
        );
    }
}
