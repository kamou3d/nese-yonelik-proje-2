package com.irispca;

import com.irispca.model.DatasetSummary;
import com.irispca.model.IrisRecord;
import com.irispca.model.PcaResult;
import com.irispca.model.PreprocessedDataset;
import com.irispca.service.DataPreprocessingService;
import com.irispca.service.DatasetExplorationService;
import com.irispca.service.IrisDataLoaderService;
import com.irispca.service.PcaAnalysisService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

@SpringBootTest
@ActiveProfiles("test")
class PcaAnalysisServiceTest {

    @Autowired
    private IrisDataLoaderService loaderService;

    @Autowired
    private DatasetExplorationService explorationService;

    @Autowired
    private DataPreprocessingService preprocessingService;

    @Autowired
    private PcaAnalysisService pcaService;

    @Test
    void irisDatasetLoads150BalancedRecords() {
        List<IrisRecord> records = loaderService.loadFromClasspath("data/iris.csv");
        assertThat(records).hasSize(150);

        DatasetSummary summary = explorationService.analyzeDataset(records);
        assertThat(summary.totalSamples()).isEqualTo(150);
        assertThat(summary.featureCount()).isEqualTo(4);
        assertThat(summary.missingValueCount()).isZero();
        assertThat(summary.classDistribution())
                .containsEntry("Iris-setosa", 50L)
                .containsEntry("Iris-versicolor", 50L)
                .containsEntry("Iris-virginica", 50L);
    }

    @Test
    void pcaExplainsExpectedVarianceOnStandardizedIris() {
        List<IrisRecord> records = loaderService.loadFromClasspath("data/iris.csv");
        PreprocessedDataset preprocessed = preprocessingService.standardize(records);

        PcaResult result = pcaService.applyPca(preprocessed, 2);

        assertThat(result.projectedData()).hasDimensions(150, 2);
        // Standartlaştırılmış Iris veri setinde PC1 ~%72.77, PC2 ~%23.03, toplam ~%95.80
        assertThat(result.explainedVarianceRatio()[0]).isCloseTo(0.7277, within(0.01));
        assertThat(result.explainedVarianceRatio()[1]).isCloseTo(0.2303, within(0.01));
        assertThat(result.totalExplainedVarianceForSelectedComponents()).isCloseTo(0.9580, within(0.01));

        // Özdeğerlerin toplamı standartlaştırılmış veride öznitelik sayısına (4.0) eşittir
        double eigenSum = 0.0;
        for (double ev : result.eigenvalues()) {
            eigenSum += ev;
        }
        assertThat(eigenSum).isCloseTo(4.0, within(1e-6));
    }
}
