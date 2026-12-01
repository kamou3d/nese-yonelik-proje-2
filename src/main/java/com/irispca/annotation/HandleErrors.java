package com.irispca.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Metodda oluşabilecek istisnaların ErrorHandlingAspect tarafından
 * yakalanmasını, kategorize edilmesini ve merkezi olarak loglanmasını sağlar.
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface HandleErrors {
    String context() default "";
}
