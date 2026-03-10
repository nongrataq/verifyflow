package com.verifyflow;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class VerifyFlowApplication {
    public static void main(String[] args) {
        SpringApplication.run(VerifyFlowApplication.class, args);
    }
}
