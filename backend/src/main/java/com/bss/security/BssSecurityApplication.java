package com.bss.security;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class BssSecurityApplication {

    public static void main(String[] args) {
        SpringApplication.run(BssSecurityApplication.class, args);
    }
}
