package com.irispca.aspect;

import com.irispca.annotation.HandleErrors;
import com.irispca.exception.DataValidationException;
import com.irispca.exception.PcaComputationException;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterThrowing;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Servis katmanında fırlatılan hataları merkezi olarak yakalayan,
 * hata tipine göre kategorize eden ve hem konsola hem logs/errors.log dosyasına
 * ayrıntılı şekilde kaydeden AOP Aspect.
 */
@Aspect
@Component
@Order(3)
public class ErrorHandlingAspect {

    private static final Logger log = LoggerFactory.getLogger(ErrorHandlingAspect.class);

    @AfterThrowing(pointcut = "@annotation(handleErrors)", throwing = "ex")
    public void handleException(JoinPoint joinPoint, HandleErrors handleErrors, Throwable ex) {
        String context = (handleErrors.context() != null && !handleErrors.context().isBlank())
                ? handleErrors.context()
                : joinPoint.getSignature().getName();
        String method = joinPoint.getSignature().toShortString();

        if (ex instanceof DataValidationException dve) {
            log.error("[AOP-ERROR] [DOĞRULAMA HATASI] Bağlam: '{}' | Metod: {} | Kural: {} | Detay: {}",
                    context, method, dve.getValidationRule(), dve.getMessage());
        } else if (ex instanceof PcaComputationException pce) {
            log.error("[AOP-ERROR] [PCA HESAPLAMA HATASI] Bağlam: '{}' | Metod: {} | Detay: {}",
                    context, method, pce.getMessage(), pce);
        } else {
            log.error("[AOP-ERROR] [BEKLENMEYEN HATA] Bağlam: '{}' | Metod: {} | Tip: {} | Detay: {}",
                    context, method, ex.getClass().getName(), ex.getMessage(), ex);
        }
    }
}
