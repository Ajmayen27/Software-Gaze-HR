package com.ajmayen.softwaregazehr;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class SoftwareGazeHrApplication {

    public static void main(String[] args) {
        SpringApplication.run(SoftwareGazeHrApplication.class, args);
    }

}
