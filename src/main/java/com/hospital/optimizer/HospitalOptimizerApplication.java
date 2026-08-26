package com.hospital.optimizer;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class HospitalOptimizerApplication {
    public static void main(String[] args) {
        SpringApplication.run(HospitalOptimizerApplication.class, args);
    }
}
