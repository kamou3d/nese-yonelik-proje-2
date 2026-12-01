package com.irispca.service;

import com.irispca.annotation.HandleErrors;
import com.irispca.annotation.LogExecution;
import com.irispca.annotation.MeasurePerformance;
import com.irispca.annotation.ValidateData;
import com.irispca.exception.PcaComputationException;
import com.irispca.model.PcaResult;
import com.irispca.model.PerformanceMetric;
import org.knowm.xchart.BitmapEncoder;
import org.knowm.xchart.CategoryChart;
import org.knowm.xchart.CategoryChartBuilder;
import org.knowm.xchart.XYChart;
import org.knowm.xchart.XYChartBuilder;
import org.knowm.xchart.XYSeries;
import org.knowm.xchart.style.Styler;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * PCA analiz sonuçlarını ve AOP performans metriklerini yüksek çözünürlüklü
 * PNG grafikler halinde görselleştirir.
 */
@Service
public class VisualizationService {

    private static final Color[] SPECIES_COLORS = {
            new Color(31, 119, 180),  // Iris-setosa (Mavi)
            new Color(255, 127, 14),  // Iris-versicolor (Turuncu)
            new Color(44, 160, 44)    // Iris-virginica (Yeşil)
    };

    @LogExecution(step = "2D PCA Dağılım Grafiği Oluşturma")
    @MeasurePerformance(operation = "Visualization.generatePcaScatterChart")
    @ValidateData
    @HandleErrors(context = "PCA 2D grafik oluşturma")
    public Path generatePcaScatterChart(PcaResult result, Path outputDir) {
        ensureDir(outputDir);
        double pc1Pct = result.explainedVarianceRatio()[0] * 100.0;
        double pc2Pct = result.explainedVarianceRatio()[1] * 100.0;

        XYChart chart = new XYChartBuilder()
                .width(960)
                .height(640)
                .title("Iris Veri Seti - 2D PCA Projeksiyonu (PC1 vs PC2)")
                .xAxisTitle(String.format(Locale.US, "PC1 (Açıklanan Varyans: %.2f%%)", pc1Pct))
                .yAxisTitle(String.format(Locale.US, "PC2 (Açıklanan Varyans: %.2f%%)", pc2Pct))
                .build();

        chart.getStyler().setDefaultSeriesRenderStyle(XYSeries.XYSeriesRenderStyle.Scatter);
        chart.getStyler().setChartBackgroundColor(Color.WHITE);
        chart.getStyler().setPlotBackgroundColor(new Color(248, 249, 250));
        chart.getStyler().setLegendPosition(Styler.LegendPosition.InsideNE);
        chart.getStyler().setMarkerSize(8);
        chart.getStyler().setSeriesColors(SPECIES_COLORS);

        Map<String, List<Double>> xBySpecies = new LinkedHashMap<>();
        Map<String, List<Double>> yBySpecies = new LinkedHashMap<>();

        for (int i = 0; i < result.projectedData().length; i++) {
            String species = result.labels().get(i);
            xBySpecies.computeIfAbsent(species, k -> new ArrayList<>()).add(result.projectedData()[i][0]);
            yBySpecies.computeIfAbsent(species, k -> new ArrayList<>()).add(result.projectedData()[i][1]);
        }

        for (String species : xBySpecies.keySet()) {
            chart.addSeries(species, xBySpecies.get(species), yBySpecies.get(species));
        }

        return saveChart(chart, outputDir.resolve("01_pca_2d_scatter"));
    }

    @LogExecution(step = "Scree / Açıklanan Varyans Grafiği Oluşturma")
    @MeasurePerformance(operation = "Visualization.generateScreePlot")
    @ValidateData
    @HandleErrors(context = "Scree plot oluşturma")
    public Path generateScreePlot(PcaResult result, Path outputDir) {
        ensureDir(outputDir);
        CategoryChart chart = new CategoryChartBuilder()
                .width(900)
                .height(580)
                .title("PCA Açıklanan ve Kümülatif Varyans Oranları (Scree Plot)")
                .xAxisTitle("Temel Bileşen")
                .yAxisTitle("Varyans Oranı (%)")
                .build();

        chart.getStyler().setChartBackgroundColor(Color.WHITE);
        chart.getStyler().setPlotBackgroundColor(new Color(248, 249, 250));
        chart.getStyler().setLegendPosition(Styler.LegendPosition.InsideNW);
        chart.getStyler().setLabelsVisible(true);
        chart.getStyler().setYAxisMin(0.0);
        chart.getStyler().setYAxisMax(105.0);
        chart.getStyler().setSeriesColors(new Color[]{
                new Color(52, 152, 219),
                new Color(231, 76, 60)
        });

        List<String> components = new ArrayList<>();
        List<Double> individualPct = new ArrayList<>();
        List<Double> cumulativePct = new ArrayList<>();

        for (int i = 0; i < result.explainedVarianceRatio().length; i++) {
            components.add("PC" + (i + 1));
            individualPct.add(round2(result.explainedVarianceRatio()[i] * 100.0));
            cumulativePct.add(round2(result.cumulativeVarianceRatio()[i] * 100.0));
        }

        chart.addSeries("Bireysel Varyans (%)", components, individualPct);
        chart.addSeries("Kümülatif Varyans (%)", components, cumulativePct);

        return saveChart(chart, outputDir.resolve("02_scree_explained_variance"));
    }

    @LogExecution(step = "PCA Öznitelik Yükleri Grafiği Oluşturma")
    @MeasurePerformance(operation = "Visualization.generateLoadingsChart")
    @ValidateData
    @HandleErrors(context = "Loadings grafiği oluşturma")
    public Path generateLoadingsChart(PcaResult result, Path outputDir) {
        ensureDir(outputDir);
        CategoryChart chart = new CategoryChartBuilder()
                .width(900)
                .height(580)
                .title("PCA Öznitelik Yükleri (PC1 ve PC2 Özvektör Katsayıları)")
                .xAxisTitle("Iris Öznitelikleri")
                .yAxisTitle("Özvektör Katsayısı (Loading)")
                .build();

        chart.getStyler().setChartBackgroundColor(Color.WHITE);
        chart.getStyler().setPlotBackgroundColor(new Color(248, 249, 250));
        chart.getStyler().setLegendPosition(Styler.LegendPosition.InsideNE);
        chart.getStyler().setLabelsVisible(true);
        chart.getStyler().setSeriesColors(new Color[]{
                new Color(41, 128, 185),
                new Color(142, 68, 173)
        });

        List<String> featureLabels = List.of("Sepal Len", "Sepal Wid", "Petal Len", "Petal Wid");
        List<Double> pc1Loadings = new ArrayList<>();
        List<Double> pc2Loadings = new ArrayList<>();
        for (int f = 0; f < result.featureNames().length; f++) {
            pc1Loadings.add(round3(result.eigenvectors()[f][0]));
            pc2Loadings.add(round3(result.eigenvectors()[f][1]));
        }

        chart.addSeries("PC1 Yükleri", featureLabels, pc1Loadings);
        chart.addSeries("PC2 Yükleri", featureLabels, pc2Loadings);

        return saveChart(chart, outputDir.resolve("03_pca_loadings"));
    }

    @LogExecution(step = "AOP Performans Metrikleri Grafiği Oluşturma")
    @MeasurePerformance(operation = "Visualization.generatePerformanceChart")
    @HandleErrors(context = "Performans grafiği oluşturma")
    public Path generatePerformanceChart(List<PerformanceMetric> metrics, Path outputDir) {
        ensureDir(outputDir);
        CategoryChart chart = new CategoryChartBuilder()
                .width(1050)
                .height(600)
                .title("AOP ile Ölçülen Metod Performans Süreleri (Ortalama ms)")
                .xAxisTitle("İşlem / Metod")
                .yAxisTitle("Ortalama Çalışma Süresi (ms)")
                .build();

        chart.getStyler().setChartBackgroundColor(Color.WHITE);
        chart.getStyler().setPlotBackgroundColor(new Color(248, 249, 250));
        chart.getStyler().setLegendVisible(false);
        chart.getStyler().setXAxisLabelRotation(25);
        chart.getStyler().setLabelsVisible(true);
        chart.getStyler().setSeriesColors(new Color[]{new Color(39, 174, 96)});

        List<String> names = new ArrayList<>();
        List<Double> avgDurations = new ArrayList<>();
        for (PerformanceMetric m : metrics) {
            names.add(shortenMethodName(m.getMethodName()));
            avgDurations.add(round3(m.getAvgDurationMs()));
        }

        if (!names.isEmpty()) {
            chart.addSeries("Ortalama Süre (ms)", names, avgDurations);
        }

        return saveChart(chart, outputDir.resolve("04_aop_performance_metrics"));
    }

    private void ensureDir(Path dir) {
        try {
            Files.createDirectories(dir);
        } catch (IOException e) {
            throw new PcaComputationException("Grafik dizini oluşturulamadı: " + dir, e);
        }
    }

    private Path saveChart(org.knowm.xchart.internal.chartpart.Chart<?, ?> chart, Path basePathWithoutExt) {
        try {
            BitmapEncoder.saveBitmap(chart, basePathWithoutExt.toString(), BitmapEncoder.BitmapFormat.PNG);
            return Path.of(basePathWithoutExt + ".png");
        } catch (IOException e) {
            throw new PcaComputationException("Grafik PNG olarak kaydedilemedi: " + basePathWithoutExt, e);
        }
    }

    private double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    private double round3(double v) {
        return Math.round(v * 1000.0) / 1000.0;
    }

    private String shortenMethodName(String name) {
        int dot = name.indexOf('.');
        return dot >= 0 && name.length() > 28 ? name.substring(dot + 1) : name;
    }
}
