package com.example.fourmemory;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class FourMemoryApplication {

    public static void main(String[] args) {
        SpringApplication.run(
                FourMemoryApplication.class,
                args
        );
    }
}