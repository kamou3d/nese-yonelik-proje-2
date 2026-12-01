package com.irispca.aspect;

import com.irispca.annotation.LogExecution;
import com.irispca.model.DatasetSummary;
import com.irispca.model.PcaResult;
import com.irispca.model.PreprocessedDataset;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.AfterThrowing;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.nio.file.Path;
import java.util.Collection;
import java.util.Locale;

/**
 * İşlem adımlarının başlangıç, bitiş ve çıktı özetlerini otomatik loglayan AOP Aspect.
 */
@Aspect
@Component
@Order(1)
public class LoggingAspect {

    private static final Logger log = LoggerFactory.getLogger(LoggingAspect.class);

    @Before("@annotation(logExecution)")
    public void logMethodStart(JoinPoint joinPoint, LogExecution logExecution) {
        String stepName = resolveStepName(joinPoint, logExecution);
        String argsSummary = summarizeArgs(joinPoint.getArgs());
        log.info("[AOP-LOG] >>> BAŞLADI | Adım: '{}' | Metod: {} | Parametreler: [{}]",
                stepName, joinPoint.getSignature().toShortString(), argsSummary);
    }

    @AfterReturning(pointcut = "@annotation(logExecution)", returning = "result")
    public void logMethodSuccess(JoinPoint joinPoint, LogExecution logExecution, Object result) {
        String stepName = resolveStepName(joinPoint, logExecution);
        log.info("[AOP-LOG] <<< TAMAMLANDI | Adım: '{}' | Sonuç: {}",
                stepName, summarizeReturnValue(result));
    }

    @AfterThrowing(pointcut = "@annotation(logExecution)", throwing = "ex")
    public void logMethodFailure(JoinPoint joinPoint, LogExecution logExecution, Throwable ex) {
        String stepName = resolveStepName(joinPoint, logExecution);
        log.warn("[AOP-LOG] !!! BAŞARISIZ | Adım: '{}' | Hata Tipi: {} | Mesaj: {}",
                stepName, ex.getClass().getSimpleName(), ex.getMessage());
    }

    private String resolveStepName(JoinPoint joinPoint, LogExecution annotation) {
        return (annotation.step() != null && !annotation.step().isBlank())
                ? annotation.step()
                : joinPoint.getSignature().getName();
    }

    private String summarizeArgs(Object[] args) {
        if (args == null || args.length == 0) {
            return "yok";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < args.length; i++) {
            if (i > 0) sb.append(", ");
            Object arg = args[i];
            if (arg == null) {
                sb.append("null");
            } else if (arg instanceof Collection<?> c) {
                sb.append(arg.getClass().getSimpleName()).append("(size=").append(c.size()).append(")");
            } else if (arg instanceof PreprocessedDataset pd) {
                sb.append("PreprocessedDataset(").append(pd.sampleCount()).append("x").append(pd.featureCount()).append(")");
            } else if (arg instanceof PcaResult pr) {
                sb.append("PcaResult(k=").append(pr.numComponents()).append(")");
            } else {
                sb.append(arg);
            }
        }
        return sb.toString();
    }

    private String summarizeReturnValue(Object result) {
        if (result == null) {
            return "void/null";
        }
        if (result instanceof Collection<?> c) {
            return c.getClass().getSimpleName() + "(size=" + c.size() + ")";
        }
        if (result instanceof DatasetSummary ds) {
            return "DatasetSummary(samples=" + ds.totalSamples() + ", features=" + ds.featureCount() + ")";
        }
        if (result instanceof PreprocessedDataset pd) {
            return "PreprocessedDataset(" + pd.sampleCount() + "x" + pd.featureCount() + ")";
        }
        if (result instanceof PcaResult pr) {
            return String.format(Locale.US, "PcaResult(k=%d, explainedVariance=%.2f%%)",
                    pr.numComponents(), pr.totalExplainedVarianceForSelectedComponents() * 100.0);
        }
        if (result instanceof Path p) {
            return "Dosya=" + p;
        }
        return result.getClass().getSimpleName();
    }
}
