package com.agileflow;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class AgileFlowApplication {

    public static void main(String[] args) {
        SpringApplication.run(AgileFlowApplication.class, args);
    }
}
