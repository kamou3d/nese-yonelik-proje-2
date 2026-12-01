package com.irispca;

import com.irispca.exception.DataValidationException;
import com.irispca.model.IrisRecord;
import com.irispca.model.PerformanceMetric;
import com.irispca.model.PreprocessedDataset;
import com.irispca.service.DataPreprocessingService;
import com.irispca.service.IrisDataLoaderService;
import com.irispca.service.PcaAnalysisService;
import com.irispca.service.PerformanceMetricsRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
class AopIntegrationTest {

    @Autowired
    private IrisDataLoaderService loaderService;

    @Autowired
    private DataPreprocessingService preprocessingService;

    @Autowired
    private PcaAnalysisService pcaService;

    @Autowired
    private PerformanceMetricsRegistry metricsRegistry;

    @BeforeEach
    void resetMetrics() {
        metricsRegistry.clear();
    }

    @Test
    void performanceAspectRecordsMethodTimings() {
        List<IrisRecord> records = loaderService.loadFromClasspath("data/iris.csv");
        PreprocessedDataset preprocessed = preprocessingService.standardize(records);
        pcaService.applyPca(preprocessed, 2);

        PerformanceMetric loadMetric = metricsRegistry.getMetric("IrisDataLoader.loadFromClasspath");
        PerformanceMetric prepMetric = metricsRegistry.getMetric("DataPreprocessing.standardize");
        PerformanceMetric pcaMetric = metricsRegistry.getMetric("PcaAnalysis.applyPca");

        assertThat(loadMetric).isNotNull();
        assertThat(loadMetric.getCallCount()).isEqualTo(1);
        assertThat(loadMetric.getErrorCount()).isZero();
        assertThat(loadMetric.getTotalDurationMs()).isGreaterThan(0.0);

        assertThat(prepMetric).isNotNull();
        assertThat(prepMetric.getCallCount()).isEqualTo(1);

        assertThat(pcaMetric).isNotNull();
        assertThat(pcaMetric.getCallCount()).isEqualTo(1);
    }

    @Test
    void validationAspectRejectsInvalidComponentCountAndRecordsError() {
        List<IrisRecord> records = loaderService.loadFromClasspath("data/iris.csv");
        PreprocessedDataset preprocessed = preprocessingService.standardize(records);

        assertThatThrownBy(() -> pcaService.applyPca(preprocessed, 7))
                .isInstanceOf(DataValidationException.class)
                .hasMessageContaining("1 ile 4");

        PerformanceMetric pcaMetric = metricsRegistry.getMetric("PcaAnalysis.applyPca");
        assertThat(pcaMetric).isNotNull();
        assertThat(pcaMetric.getErrorCount()).isEqualTo(1);
    }

    @Test
    void validationAspectRejectsNegativeAndNaNMeasurements() {
        List<IrisRecord> negativeRecord = List.of(
                new IrisRecord(-1.0, 3.0, 1.4, 0.2, "Iris-setosa")
        );
        assertThatThrownBy(() -> preprocessingService.standardize(negativeRecord))
                .isInstanceOf(DataValidationException.class)
                .hasMessageContaining("pozitif");

        List<IrisRecord> nanRecord = List.of(
                new IrisRecord(Double.NaN, 3.0, 1.4, 0.2, "Iris-setosa")
        );
        assertThatThrownBy(() -> preprocessingService.standardize(nanRecord))
                .isInstanceOf(DataValidationException.class)
                .hasMessageContaining("NaN");
    }
}
