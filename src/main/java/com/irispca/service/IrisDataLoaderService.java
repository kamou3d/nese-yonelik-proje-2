package com.irispca.service;

import com.irispca.annotation.HandleErrors;
import com.irispca.annotation.LogExecution;
import com.irispca.annotation.MeasurePerformance;
import com.irispca.annotation.ValidateData;
import com.irispca.exception.PcaComputationException;
import com.irispca.model.IrisRecord;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Iris veri setini CSV kaynağından okuyup IrisRecord listesine dönüştürür.
 */
@Service
public class IrisDataLoaderService {

    @LogExecution(step = "Iris CSV Veri Seti Yükleme")
    @MeasurePerformance(operation = "IrisDataLoader.loadFromClasspath")
    @ValidateData(checkBotanicalRanges = false)
    @HandleErrors(context = "Veri seti yükleme")
    public List<IrisRecord> loadFromClasspath(String resourcePath) {
        ClassPathResource resource = new ClassPathResource(resourcePath);
        if (!resource.exists()) {
            throw new PcaComputationException("Iris veri seti kaynağı bulunamadı: " + resourcePath);
        }

        List<IrisRecord> records = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8))) {
            String header = reader.readLine();
            if (header == null) {
                throw new PcaComputationException("CSV dosyası boş: " + resourcePath);
            }

            String line;
            int lineNumber = 1;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                String trimmed = line.trim();
                if (trimmed.isEmpty()) {
                    continue;
                }
                String[] parts = trimmed.split(",");
                if (parts.length != 5) {
                    throw new PcaComputationException(
                            "Satır " + lineNumber + " beklenen 5 sütun yerine " + parts.length + " sütun içeriyor.");
                }
                double sepalLength = Double.parseDouble(parts[0].trim());
                double sepalWidth = Double.parseDouble(parts[1].trim());
                double petalLength = Double.parseDouble(parts[2].trim());
                double petalWidth = Double.parseDouble(parts[3].trim());
                String species = parts[4].trim();

                records.add(new IrisRecord(sepalLength, sepalWidth, petalLength, petalWidth, species));
            }
        } catch (IOException | NumberFormatException e) {
            throw new PcaComputationException("Iris CSV okuma/ayrıştırma hatası: " + e.getMessage(), e);
        }
        return records;
    }
}
