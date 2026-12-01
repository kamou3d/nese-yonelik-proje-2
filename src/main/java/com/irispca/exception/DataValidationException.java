package com.irispca.exception;

/**
 * AOP DataValidationAspect tarafından veri bütünlüğü veya parametre
 * kuralları ihlal edildiğinde fırlatılan özel doğrulama hatası.
 */
public class DataValidationException extends RuntimeException {
    private final String validationRule;

    public DataValidationException(String validationRule, String message) {
        super(message);
        this.validationRule = validationRule;
    }

    public String getValidationRule() {
        return validationRule;
    }
}
