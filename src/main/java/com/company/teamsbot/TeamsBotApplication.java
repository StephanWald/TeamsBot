package com.company.teamsbot;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;

@SpringBootApplication
@ComponentScan(basePackages = {"com.company.teamsbot"})
public class TeamsBotApplication {
    public static void main(String[] args) {
        SpringApplication.run(TeamsBotApplication.class, args);
    }
}