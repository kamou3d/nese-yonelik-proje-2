package com.irispca.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Metodun başlangıç, bitiş ve adım detaylarının LoggingAspect tarafından
 * otomatik olarak loglanmasını sağlar.
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface LogExecution {
    String step() default "";
}
