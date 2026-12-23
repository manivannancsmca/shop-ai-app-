package com.shop.productcommand;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling // needed by OutboxCleanupJob
public class ProductCommandApplication {

    public static void main(String[] args) {
        SpringApplication.run(ProductCommandApplication.class, args);
    }
}
