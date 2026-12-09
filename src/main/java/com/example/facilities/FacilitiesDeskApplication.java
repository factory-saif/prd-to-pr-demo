package com.example.facilities;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class FacilitiesDeskApplication {

    public static void main(String[] args) {
        SpringApplication.run(FacilitiesDeskApplication.class, args);
    }
}
