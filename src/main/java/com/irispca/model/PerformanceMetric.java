package com.irispca.model;

import java.time.LocalDateTime;

/**
 * AOP PerformanceMonitoringAspect tarafından toplanan metod performans metriği.
 */
public class PerformanceMetric {
    private final String methodName;
    private long callCount;
    private long errorCount;
    private long totalDurationNanos;
    private long minDurationNanos = Long.MAX_VALUE;
    private long maxDurationNanos = Long.MIN_VALUE;
    private long totalMemoryDeltaBytes;
    private LocalDateTime lastExecutedAt;

    public PerformanceMetric(String methodName) {
        this.methodName = methodName;
    }

    public synchronized void recordSuccess(long durationNanos, long memoryDeltaBytes) {
        this.callCount++;
        this.totalDurationNanos += durationNanos;
        this.minDurationNanos = Math.min(this.minDurationNanos, durationNanos);
        this.maxDurationNanos = Math.max(this.maxDurationNanos, durationNanos);
        this.totalMemoryDeltaBytes += memoryDeltaBytes;
        this.lastExecutedAt = LocalDateTime.now();
    }

    public synchronized void recordError(long durationNanos) {
        this.callCount++;
        this.errorCount++;
        this.totalDurationNanos += durationNanos;
        this.minDurationNanos = Math.min(this.minDurationNanos, durationNanos);
        this.maxDurationNanos = Math.max(this.maxDurationNanos, durationNanos);
        this.lastExecutedAt = LocalDateTime.now();
    }

    public synchronized void incrementErrorCountOnly() {
        this.errorCount++;
    }

    public String getMethodName() {
        return methodName;
    }

    public synchronized long getCallCount() {
        return callCount;
    }

    public synchronized long getErrorCount() {
        return errorCount;
    }

    public synchronized double getTotalDurationMs() {
        return totalDurationNanos / 1_000_000.0;
    }

    public synchronized double getAvgDurationMs() {
        return callCount == 0 ? 0.0 : (totalDurationNanos / (double) callCount) / 1_000_000.0;
    }

    public synchronized double getMinDurationMs() {
        return minDurationNanos == Long.MAX_VALUE ? 0.0 : minDurationNanos / 1_000_000.0;
    }

    public synchronized double getMaxDurationMs() {
        return maxDurationNanos == Long.MIN_VALUE ? 0.0 : maxDurationNanos / 1_000_000.0;
    }

    public synchronized double getAvgMemoryDeltaKb() {
        return callCount == 0 ? 0.0 : (totalMemoryDeltaBytes / (double) callCount) / 1024.0;
    }

    public synchronized LocalDateTime getLastExecutedAt() {
        return lastExecutedAt;
    }
}
