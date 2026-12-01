package com.irispca.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Metod çağrılarının çalışma süresini (ns/ms) ve bellek değişimini ölçerek
 * PerformanceMetricsRegistry'ye kaydeder.
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface MeasurePerformance {
    String operation() default "";
}
