package com.agentnexus;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class AgentNexusApplication {
    public static void main(String[] args) {
        SpringApplication.run(AgentNexusApplication.class, args);
    }
}
