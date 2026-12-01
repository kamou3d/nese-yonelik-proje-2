package com.irispca.service;

import com.irispca.annotation.HandleErrors;
import com.irispca.annotation.LogExecution;
import com.irispca.annotation.MeasurePerformance;
import com.irispca.annotation.ValidateData;
import com.irispca.model.PcaResult;
import com.irispca.model.PreprocessedDataset;
import org.apache.commons.math3.linear.Array2DRowRealMatrix;
import org.apache.commons.math3.linear.EigenDecomposition;
import org.apache.commons.math3.linear.RealMatrix;
import org.apache.commons.math3.stat.correlation.Covariance;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.Comparator;
import java.util.Locale;
import java.util.stream.IntStream;

/**
 * Standartlaştırılmış Iris veri seti üzerinde Temel Bileşenler Analizi (PCA) uygular.
 * Adımlar:
 * 1. Kovaryans matrisinin hesaplanması
 * 2. Özdeğer (eigenvalue) ve özvektör (eigenvector) ayrışımı
 * 3. Özdeğerlerin büyükten küçüğe sıralanması
 * 4. Açıklanan varyans ve kümülatif varyans oranlarının hesaplanması
 * 5. Verinin ilk k temel bileşen uzayına izdüşümü (projeksiyon)
 */
@Service
public class PcaAnalysisService {

    @LogExecution(step = "Temel Bileşenler Analizi (PCA) Hesaplama")
    @MeasurePerformance(operation = "PcaAnalysis.applyPca")
    @ValidateData
    @HandleErrors(context = "PCA analizi")
    public PcaResult applyPca(PreprocessedDataset dataset, int numComponents) {
        RealMatrix xMatrix = new Array2DRowRealMatrix(dataset.standardizedFeatures(), false);
        int featureCount = dataset.featureCount();

        // 1. Kovaryans matrisi (standartlaştırılmış veride korelasyon matrisine eşittir)
        Covariance covariance = new Covariance(xMatrix);
        RealMatrix covMatrix = covariance.getCovarianceMatrix();

        // 2. Özdeğer ve özvektör ayrışımı
        EigenDecomposition eigenDecomposition = new EigenDecomposition(covMatrix);
        double[] rawEigenvalues = eigenDecomposition.getRealEigenvalues();

        // 3. Özdeğerleri büyükten küçüğe sırala
        Integer[] order = IntStream.range(0, featureCount)
                .boxed()
                .sorted(Comparator.comparingDouble((Integer i) -> rawEigenvalues[i]).reversed())
                .toArray(Integer[]::new);

        double[] sortedEigenvalues = new double[featureCount];
        double[][] sortedEigenvectors = new double[featureCount][featureCount]; // [feature][pcIndex]

        for (int pc = 0; pc < featureCount; pc++) {
            int origIdx = order[pc];
            sortedEigenvalues[pc] = Math.max(0.0, rawEigenvalues[origIdx]);
            double[] vec = eigenDecomposition.getEigenvector(origIdx).toArray();

            // Deterministik işaret kuralı: en büyük mutlak bileşen pozitif olsun
            int maxAbsIdx = 0;
            for (int f = 1; f < featureCount; f++) {
                if (Math.abs(vec[f]) > Math.abs(vec[maxAbsIdx])) {
                    maxAbsIdx = f;
                }
            }
            double sign = vec[maxAbsIdx] < 0 ? -1.0 : 1.0;
            for (int f = 0; f < featureCount; f++) {
                sortedEigenvectors[f][pc] = vec[f] * sign;
            }
        }

        // 4. Açıklanan varyans ve kümülatif varyans oranları
        double totalVariance = Arrays.stream(sortedEigenvalues).sum();
        double[] explainedRatio = new double[featureCount];
        double[] cumulativeRatio = new double[featureCount];
        double running = 0.0;
        for (int i = 0; i < featureCount; i++) {
            explainedRatio[i] = totalVariance > 0 ? sortedEigenvalues[i] / totalVariance : 0.0;
            running += explainedRatio[i];
            cumulativeRatio[i] = running;
        }

        // 5. İlk numComponents özvektörden projeksiyon matrisi W_k oluştur ve Z = X * W_k hesapla
        double[][] wData = new double[featureCount][numComponents];
        for (int f = 0; f < featureCount; f++) {
            System.arraycopy(sortedEigenvectors[f], 0, wData[f], 0, numComponents);
        }
        RealMatrix wMatrix = new Array2DRowRealMatrix(wData, false);
        RealMatrix projectedMatrix = xMatrix.multiply(wMatrix);

        return new PcaResult(
                numComponents,
                projectedMatrix.getData(),
                covMatrix.getData(),
                sortedEigenvalues,
                sortedEigenvectors,
                explainedRatio,
                cumulativeRatio,
                dataset.labels(),
                dataset.featureNames()
        );
    }

    public String formatPcaReport(PcaResult result) {
        StringBuilder sb = new StringBuilder();
        String line = "=".repeat(96);
        sb.append("\n").append(line).append("\n");
        sb.append("                    TEMEL BİLEŞENLER ANALİZİ (PCA) SONUÇ RAPORU\n");
        sb.append(line).append("\n");
        sb.append(String.format(Locale.US, "Seçilen Bileşen Sayısı      : %d%n", result.numComponents()));
        sb.append(String.format(Locale.US, "Toplam Açıklanan Varyans    : %.2f%%%n%n",
                result.totalExplainedVarianceForSelectedComponents() * 100.0));

        sb.append(String.format(Locale.US, "%-12s | %12s | %22s | %22s%n",
                "Bileşen", "Özdeğer", "Açıklanan Varyans (%)", "Kümülatif Varyans (%)"));
        sb.append("-".repeat(78)).append("\n");
        for (int i = 0; i < result.eigenvalues().length; i++) {
            sb.append(String.format(Locale.US, "PC%-10d | %12.4f | %21.2f%% | %21.2f%%%n",
                    i + 1,
                    result.eigenvalues()[i],
                    result.explainedVarianceRatio()[i] * 100.0,
                    result.cumulativeVarianceRatio()[i] * 100.0));
        }

        sb.append("\nBileşen Yükleri (Eigenvector Loadings):\n");
        sb.append(String.format(Locale.US, "%-20s | %10s | %10s | %10s | %10s%n",
                "Öznitelik", "PC1", "PC2", "PC3", "PC4"));
        sb.append("-".repeat(72)).append("\n");
        for (int f = 0; f < result.featureNames().length; f++) {
            double[] row = result.eigenvectors()[f];
            sb.append(String.format(Locale.US, "%-20s | %+10.4f | %+10.4f | %+10.4f | %+10.4f%n",
                    result.featureNames()[f], row[0], row[1], row[2], row[3]));
        }

        sb.append("\nİlk 5 Gözlemin PCA İzdüşümü:\n");
        for (int i = 0; i < Math.min(5, result.projectedData().length); i++) {
            double[] proj = result.projectedData()[i];
            sb.append(String.format(Locale.US, "  #%d [%-15s] -> ", i + 1, result.labels().get(i)));
            for (int c = 0; c < proj.length; c++) {
                sb.append(String.format(Locale.US, "PC%d=%+7.4f ", c + 1, proj[c]));
            }
            sb.append("\n");
        }
        sb.append(line).append("\n");
        return sb.toString();
    }
}
