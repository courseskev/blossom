package com.blossom;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class BlossomApplication {

    public static void main(String[] args) {
        SpringApplication.run(BlossomApplication.class, args);
    }
}
