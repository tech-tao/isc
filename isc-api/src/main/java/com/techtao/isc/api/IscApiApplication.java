package com.techtao.isc.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = "com.techtao.isc")
public class IscApiApplication {
    public static void main(String[] args) {
        SpringApplication.run(IscApiApplication.class, args);
    }
}
