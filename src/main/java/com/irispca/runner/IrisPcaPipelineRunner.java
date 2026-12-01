package com.irispca.runner;

import com.irispca.exception.DataValidationException;
import com.irispca.model.DatasetSummary;
import com.irispca.model.IrisRecord;
import com.irispca.model.PcaResult;
import com.irispca.model.PreprocessedDataset;
import com.irispca.service.DataPreprocessingService;
import com.irispca.service.DatasetExplorationService;
import com.irispca.service.IrisDataLoaderService;
import com.irispca.service.PcaAnalysisService;
import com.irispca.service.PerformanceMetricsRegistry;
import com.irispca.service.VisualizationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.nio.file.Path;
import java.util.List;

/**
 * Uygulama başlatıldığında tüm Iris PCA + AOP akışını uçtan uca çalıştırır:
 * 1. Veri seti yükleme
 * 2. Veri seti kapsamı ve betimsel keşif
 * 3. Ön işleme (Z-score standardizasyonu)
 * 4. PCA analizi (2 bileşen)
 * 5. Görselleştirme (Scatter, Scree, Loadings)
 * 6. AOP Veri Doğrulama & Hata Yönetimi senaryosu gösterimi
 * 7. AOP Performans Metrikleri raporu, CSV dışa aktarım ve performans grafiği
 */
@Component
@Profile("!test")
public class IrisPcaPipelineRunner implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(IrisPcaPipelineRunner.class);

    private final IrisDataLoaderService loaderService;
    private final DatasetExplorationService explorationService;
    private final DataPreprocessingService preprocessingService;
    private final PcaAnalysisService pcaService;
    private final VisualizationService visualizationService;
    private final PerformanceMetricsRegistry metricsRegistry;

    @Value("${iris.dataset.path:data/iris.csv}")
    private String datasetPath;

    @Value("${iris.output.charts-dir:output/charts}")
    private String chartsDir;

    @Value("${iris.output.reports-dir:output/reports}")
    private String reportsDir;

    @Value("${iris.pca.default-components:2}")
    private int defaultComponents;

    public IrisPcaPipelineRunner(
            IrisDataLoaderService loaderService,
            DatasetExplorationService explorationService,
            DataPreprocessingService preprocessingService,
            PcaAnalysisService pcaService,
            VisualizationService visualizationService,
            PerformanceMetricsRegistry metricsRegistry) {
        this.loaderService = loaderService;
        this.explorationService = explorationService;
        this.preprocessingService = preprocessingService;
        this.pcaService = pcaService;
        this.visualizationService = visualizationService;
        this.metricsRegistry = metricsRegistry;
    }

    @Override
    public void run(String... args) throws Exception {
        log.info("================================================================================");
        log.info("   IRIS VERİ SETİ PCA ANALİZİ & SPRING AOP İZLEME PİPELINE'I BAŞLATILIYOR");
        log.info("================================================================================");

        // 1. Veri setinin yüklenmesi
        List<IrisRecord> records = loaderService.loadFromClasspath(datasetPath);

        // 2. Veri setinin kapsamı ve betimsel istatistikleri
        DatasetSummary summary = explorationService.analyzeDataset(records);
        System.out.println(explorationService.formatSummaryReport(summary));

        // 3. Ön işleme (Z-score standardizasyonu)
        PreprocessedDataset preprocessed = preprocessingService.standardize(records);

        // 4. PCA analizi (2 temel bileşen)
        PcaResult pca2d = pcaService.applyPca(preprocessed, defaultComponents);
        System.out.println(pcaService.formatPcaReport(pca2d));

        // 5. Sonuçların görselleştirilmesi
        Path chartsPath = Path.of(chartsDir);
        Path scatterPath = visualizationService.generatePcaScatterChart(pca2d, chartsPath);
        Path screePath = visualizationService.generateScreePlot(pca2d, chartsPath);
        Path loadingsPath = visualizationService.generateLoadingsChart(pca2d, chartsPath);

        // 6. AOP Veri Doğrulama ve Hata Yönetimi Gösterimi (kasıtlı hatalı girdiler)
        demonstrateAopValidationAndErrorHandling(preprocessed);

        // 7. AOP Performans Metrikleri Raporu, CSV ve Performans Grafiği
        Path perfChartPath = visualizationService.generatePerformanceChart(
                metricsRegistry.getSortedMetricsByTotalDurationDesc(), chartsPath);
        Path csvReportPath = metricsRegistry.exportToCsv(Path.of(reportsDir));

        System.out.println(metricsRegistry.formatReportTable());

        log.info("Üretilen Çıktı Dosyaları:");
        log.info("  - 2D PCA Scatter Grafiği   : {}", scatterPath.toAbsolutePath());
        log.info("  - Scree Varyans Grafiği    : {}", screePath.toAbsolutePath());
        log.info("  - PCA Yükler Grafiği       : {}", loadingsPath.toAbsolutePath());
        log.info("  - AOP Performans Grafiği   : {}", perfChartPath.toAbsolutePath());
        log.info("  - Performans CSV Raporu    : {}", csvReportPath.toAbsolutePath());
        log.info("  - Uygulama Log Dosyası     : {}", Path.of("logs/iris-pca-aop.log").toAbsolutePath());
        log.info("  - Hata Log Dosyası         : {}", Path.of("logs/errors.log").toAbsolutePath());
    }

    private void demonstrateAopValidationAndErrorHandling(PreprocessedDataset preprocessed) {
        log.info("--------------------------------------------------------------------------------");
        log.info("   AOP VERİ DOĞRULAMA & HATA YÖNETİMİ GÖSTERİMİ (Kasıtlı Geçersiz Girdiler)");
        log.info("--------------------------------------------------------------------------------");

        // Senaryo 1: Geçersiz PCA bileşen sayısı (4 öznitelik varken 10 istemek)
        try {
            pcaService.applyPca(preprocessed, 10);
        } catch (DataValidationException ex) {
            log.info("[DEMO] Beklenen doğrulama hatası yakalandı ({}): {}", ex.getValidationRule(), ex.getMessage());
        }

        // Senaryo 2: Negatif / bozuk ölçüm içeren Iris kaydı
        try {
            List<IrisRecord> corrupted = List.of(
                    new IrisRecord(-2.5, 3.1, 1.4, 0.2, "Iris-setosa")
            );
            preprocessingService.standardize(corrupted);
        } catch (DataValidationException ex) {
            log.info("[DEMO] Beklenen doğrulama hatası yakalandı ({}): {}", ex.getValidationRule(), ex.getMessage());
        }
    }
}
