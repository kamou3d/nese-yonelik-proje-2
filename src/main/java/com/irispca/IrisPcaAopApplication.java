package com.irispca;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.EnableAspectJAutoProxy;

/**
 * Iris veri seti üzerinde Temel Bileşenler Analizi (PCA) ve
 * Aspect-Oriented Programming (AOP) tabanlı izleme uygulaması.
 */
@SpringBootApplication
@EnableAspectJAutoProxy
public class IrisPcaAopApplication {

    public static void main(String[] args) {
        SpringApplication.run(IrisPcaAopApplication.class, args);
    }
}
