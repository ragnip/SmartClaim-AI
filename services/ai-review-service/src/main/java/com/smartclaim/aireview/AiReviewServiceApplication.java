package com.smartclaim.aireview;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication(scanBasePackages = {"com.smartclaim.aireview", "com.smartclaim.common"})
@ConfigurationPropertiesScan
public class AiReviewServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(AiReviewServiceApplication.class, args);
    }
}
