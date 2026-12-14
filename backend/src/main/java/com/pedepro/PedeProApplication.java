package com.pedepro;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class PedeProApplication {

    public static void main(String[] args) {
        SpringApplication.run(PedeProApplication.class, args);
    }
}
