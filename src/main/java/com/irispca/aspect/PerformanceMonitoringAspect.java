package com.irispca.aspect;

import com.irispca.annotation.MeasurePerformance;
import com.irispca.service.PerformanceMetricsRegistry;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * Metod çağrılarının nanosaniye hassasiyetinde çalışma süresini ve JVM heap bellek
 * değişimini ölçen, ardından sonuçları PerformanceMetricsRegistry'ye kaydeden AOP Aspect.
 */
@Aspect
@Component
@Order(2)
public class PerformanceMonitoringAspect {

    private static final Logger log = LoggerFactory.getLogger(PerformanceMonitoringAspect.class);

    private final PerformanceMetricsRegistry metricsRegistry;

    public PerformanceMonitoringAspect(PerformanceMetricsRegistry metricsRegistry) {
        this.metricsRegistry = metricsRegistry;
    }

    @Around("@annotation(measurePerformance)")
    public Object measureExecution(ProceedingJoinPoint pjp, MeasurePerformance measurePerformance) throws Throwable {
        String operationName = (measurePerformance.operation() != null && !measurePerformance.operation().isBlank())
                ? measurePerformance.operation()
                : pjp.getSignature().toShortString();

        Runtime runtime = Runtime.getRuntime();
        long memoryBefore = runtime.totalMemory() - runtime.freeMemory();
        long startNanos = System.nanoTime();

        try {
            Object result = pjp.proceed();
            long durationNanos = System.nanoTime() - startNanos;
            long memoryAfter = runtime.totalMemory() - runtime.freeMemory();
            long memoryDeltaBytes = memoryAfter - memoryBefore;

            metricsRegistry.recordSuccess(operationName, durationNanos, memoryDeltaBytes);
            log.info(String.format(Locale.US,
                    "[AOP-PERF] İşlem: %-40s | Süre: %8.3f ms (%d ns) | Bellek Δ: %+.2f KB",
                    operationName, durationNanos / 1_000_000.0, durationNanos, memoryDeltaBytes / 1024.0));
            return result;
        } catch (Throwable ex) {
            long durationNanos = System.nanoTime() - startNanos;
            metricsRegistry.recordError(operationName, durationNanos);
            log.warn(String.format(Locale.US,
                    "[AOP-PERF] Hatalı İşlem: %-32s | Süre: %8.3f ms | Hata: %s",
                    operationName, durationNanos / 1_000_000.0, ex.getClass().getSimpleName()));
            throw ex;
        }
    }
}
