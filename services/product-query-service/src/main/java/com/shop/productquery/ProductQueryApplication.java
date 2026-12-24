package com.shop.productquery;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling // for EmbeddingJob
public class ProductQueryApplication {

    public static void main(String[] args) {
        SpringApplication.run(ProductQueryApplication.class, args);
    }
}
