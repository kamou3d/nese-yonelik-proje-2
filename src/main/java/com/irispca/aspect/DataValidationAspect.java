package com.irispca.aspect;

import com.irispca.annotation.ValidateData;
import com.irispca.exception.DataValidationException;
import com.irispca.model.IrisRecord;
import com.irispca.model.PcaResult;
import com.irispca.model.PreprocessedDataset;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * İş mantığı çalışmadan önce metod girdilerini (Iris kayıtları, standartlaştırılmış matrisler,
 * PCA bileşen sayısı, dosya yolu vb.) otomatik olarak doğrulayan AOP Aspect.
 */
@Aspect
@Component
@Order(4)
public class DataValidationAspect {

    private static final Logger log = LoggerFactory.getLogger(DataValidationAspect.class);

    private static final double MIN_BOTANICAL_CM = 0.05;
    private static final double MAX_BOTANICAL_CM = 20.0;

    @Before("@annotation(validateData)")
    public void validateInputs(JoinPoint joinPoint, ValidateData validateData) {
        Object[] args = joinPoint.getArgs();
        String method = joinPoint.getSignature().toShortString();

        if (args == null) {
            return;
        }

        PreprocessedDataset preprocessedRef = null;
        Integer componentCountRef = null;

        for (int i = 0; i < args.length; i++) {
            Object arg = args[i];
            if (arg == null) {
                throw new DataValidationException("NULL_ARGUMENT",
                        method + " metoduna null parametre gönderildi (parametre indeksi: " + i + ").");
            }

            if (arg instanceof String str && str.isBlank()) {
                throw new DataValidationException("BLANK_STRING",
                        method + " metoduna boş metin/dosya yolu gönderildi.");
            }

            if (arg instanceof List<?> list) {
                validateIrisRecordList(list, validateData.checkBotanicalRanges());
            } else if (arg instanceof PreprocessedDataset dataset) {
                validatePreprocessedDataset(dataset);
                preprocessedRef = dataset;
            } else if (arg instanceof PcaResult pcaResult) {
                validatePcaResult(pcaResult);
            } else if (arg instanceof Integer numComponents) {
                componentCountRef = numComponents;
            }
        }

        if (preprocessedRef != null && componentCountRef != null) {
            int maxFeatures = preprocessedRef.featureCount();
            if (componentCountRef < 1 || componentCountRef > maxFeatures) {
                throw new DataValidationException("INVALID_PCA_COMPONENTS",
                        "PCA bileşen sayısı 1 ile " + maxFeatures + " arasında olmalıdır; verilen değer: " + componentCountRef);
            }
        }

        log.info("[AOP-VALIDATE] Veri doğrulama başarıyla geçti -> {}", method);
    }

    private void validateIrisRecordList(List<?> list, boolean checkBotanicalRanges) {
        if (list.isEmpty()) {
            throw new DataValidationException("EMPTY_DATASET", "Iris veri seti boş olamaz.");
        }
        for (int idx = 0; idx < list.size(); idx++) {
            Object item = list.get(idx);
            if (!(item instanceof IrisRecord r)) {
                continue;
            }
            if (r.species() == null || r.species().isBlank()) {
                throw new DataValidationException("MISSING_SPECIES",
                        "Satır #" + (idx + 1) + " için tür (species) etiketi eksik.");
            }
            double[] features = r.toFeatureArray();
            for (int f = 0; f < features.length; f++) {
                double val = features[f];
                if (Double.isNaN(val) || Double.isInfinite(val)) {
                    throw new DataValidationException("NAN_OR_INFINITE",
                            "Satır #" + (idx + 1) + " " + IrisRecord.FEATURE_NAMES[f] + " geçersiz sayı (NaN/Inf).");
                }
                if (val <= 0.0) {
                    throw new DataValidationException("NON_POSITIVE_VALUE",
                            "Satır #" + (idx + 1) + " " + IrisRecord.FEATURE_NAMES[f]
                                    + " pozitif olmalıdır (değer: " + val + ").");
                }
                if (checkBotanicalRanges && (val < MIN_BOTANICAL_CM || val > MAX_BOTANICAL_CM)) {
                    throw new DataValidationException("OUT_OF_BOTANICAL_RANGE",
                            "Satır #" + (idx + 1) + " " + IrisRecord.FEATURE_NAMES[f]
                                    + " beklenen botanik aralığın [" + MIN_BOTANICAL_CM + ", " + MAX_BOTANICAL_CM
                                    + "] dışında: " + val);
                }
            }
        }
    }

    private void validatePreprocessedDataset(PreprocessedDataset dataset) {
        if (dataset.sampleCount() < 2) {
            throw new DataValidationException("INSUFFICIENT_SAMPLES",
                    "PCA için en az 2 gözlem gereklidir; mevcut: " + dataset.sampleCount());
        }
        if (dataset.featureCount() < 1) {
            throw new DataValidationException("NO_FEATURES", "Öznitelik sayısı en az 1 olmalıdır.");
        }
        for (int i = 0; i < dataset.sampleCount(); i++) {
            for (int j = 0; j < dataset.featureCount(); j++) {
                double v = dataset.standardizedFeatures()[i][j];
                if (Double.isNaN(v) || Double.isInfinite(v)) {
                    throw new DataValidationException("INVALID_STANDARDIZED_MATRIX",
                            "Standartlaştırılmış matriste [" + i + "," + j + "] konumunda geçersiz değer (NaN/Inf).");
                }
            }
        }
    }

    private void validatePcaResult(PcaResult result) {
        if (result.projectedData() == null || result.projectedData().length == 0) {
            throw new DataValidationException("EMPTY_PCA_PROJECTION", "PCA projeksiyon verisi boş olamaz.");
        }
        if (result.numComponents() < 2) {
            throw new DataValidationException("INSUFFICIENT_COMPONENTS_FOR_2D_PLOT",
                    "2D grafik çizimi için en az 2 temel bileşen (PC1, PC2) gereklidir.");
        }
    }
}
