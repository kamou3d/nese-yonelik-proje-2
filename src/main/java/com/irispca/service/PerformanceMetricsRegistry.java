package com.irispca.service;

import com.irispca.model.PerformanceMetric;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * AOP PerformanceMonitoringAspect ve ErrorHandlingAspect tarafından toplanan
 * tüm performans ve hata metriklerini merkezi olarak saklar, raporlar ve dışa aktarır.
 */
@Service
public class PerformanceMetricsRegistry {

    private final Map<String, PerformanceMetric> metrics = new ConcurrentHashMap<>();

    public void recordSuccess(String methodName, long durationNanos, long memoryDeltaBytes) {
        metrics.computeIfAbsent(methodName, PerformanceMetric::new)
                .recordSuccess(durationNanos, memoryDeltaBytes);
    }

    public void recordError(String methodName, long durationNanos) {
        metrics.computeIfAbsent(methodName, PerformanceMetric::new)
                .recordError(durationNanos);
    }

    public void recordUnhandledError(String methodName) {
        metrics.computeIfAbsent(methodName, PerformanceMetric::new)
                .incrementErrorCountOnly();
    }

    public Collection<PerformanceMetric> getAllMetrics() {
        return Collections.unmodifiableCollection(metrics.values());
    }

    public List<PerformanceMetric> getSortedMetricsByTotalDurationDesc() {
        return metrics.values().stream()
                .sorted(Comparator.comparingDouble(PerformanceMetric::getTotalDurationMs).reversed())
                .toList();
    }

    public PerformanceMetric getMetric(String methodName) {
        return metrics.get(methodName);
    }

    public void clear() {
        metrics.clear();
    }

    public String formatReportTable() {
        StringBuilder sb = new StringBuilder();
        String line = "=".repeat(118);
        sb.append("\n").append(line).append("\n");
        sb.append("                          AOP PERFORMANS METRİKLERİ RAPORU\n");
        sb.append(line).append("\n");
        sb.append(String.format(Locale.US, "%-42s | %5s | %5s | %9s | %9s | %9s | %11s%n",
                "Metod / İşlem", "Çağrı", "Hata", "Toplam(ms)", "Ort(ms)", "Maks(ms)", "Bellek(KB)"));
        sb.append("-".repeat(118)).append("\n");

        for (PerformanceMetric m : getSortedMetricsByTotalDurationDesc()) {
            sb.append(String.format(Locale.US, "%-42s | %5d | %5d | %9.3f | %9.3f | %9.3f | %+11.2f%n",
                    truncate(m.getMethodName(), 42),
                    m.getCallCount(),
                    m.getErrorCount(),
                    m.getTotalDurationMs(),
                    m.getAvgDurationMs(),
                    m.getMaxDurationMs(),
                    m.getAvgMemoryDeltaKb()));
        }
        sb.append(line).append("\n");
        return sb.toString();
    }

    public Path exportToCsv(Path outputDir) throws IOException {
        Files.createDirectories(outputDir);
        Path csvPath = outputDir.resolve("performance_report.csv");
        StringBuilder sb = new StringBuilder();
        sb.append("method_name,call_count,error_count,total_duration_ms,avg_duration_ms,min_duration_ms,max_duration_ms,avg_memory_delta_kb\n");
        for (PerformanceMetric m : getSortedMetricsByTotalDurationDesc()) {
            sb.append(String.format(Locale.US, "\"%s\",%d,%d,%.4f,%.4f,%.4f,%.4f,%.2f%n",
                    m.getMethodName(),
                    m.getCallCount(),
                    m.getErrorCount(),
                    m.getTotalDurationMs(),
                    m.getAvgDurationMs(),
                    m.getMinDurationMs(),
                    m.getMaxDurationMs(),
                    m.getAvgMemoryDeltaKb()));
        }
        Files.writeString(csvPath, sb.toString());
        return csvPath;
    }

    private String truncate(String s, int maxLen) {
        return s.length() <= maxLen ? s : s.substring(0, maxLen - 3) + "...";
    }
}
