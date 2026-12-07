package com.founderreach;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class FounderReachApplication {

    public static void main(String[] args) {
        SpringApplication.run(FounderReachApplication.class, args);
    }
}
