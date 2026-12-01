package com.irispca.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Metod çalıştırılmadan önce DataValidationAspect tarafından
 * girdi parametrelerinin ve veri setinin doğrulanmasını tetikler.
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidateData {
    boolean checkBotanicalRanges() default true;
}
