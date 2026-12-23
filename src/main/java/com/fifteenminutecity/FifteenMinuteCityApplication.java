package com.fifteenminutecity;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Entry point - component scanning covers
 * {@code domain}, {@code application}, {@code adapter} and {@code config}
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class FifteenMinuteCityApplication {

    public static void main(String[] args) {
        SpringApplication.run(FifteenMinuteCityApplication.class, args);
    }
}
