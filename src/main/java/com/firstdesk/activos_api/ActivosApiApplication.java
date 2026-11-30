package com.firstdesk.activos_api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;

@SpringBootApplication
@EnableCaching
public class ActivosApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(ActivosApiApplication.class, args);
    }
}
