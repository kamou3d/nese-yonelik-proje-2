package com.irispca.exception;

/**
 * PCA hesaplaması veya görselleştirme sırasında oluşan hataları temsil eder.
 */
public class PcaComputationException extends RuntimeException {
    public PcaComputationException(String message) {
        super(message);
    }

    public PcaComputationException(String message, Throwable cause) {
        super(message, cause);
    }
}
