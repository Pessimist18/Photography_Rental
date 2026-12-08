package com.photography.rental;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@MapperScan("com.photography.rental.mapper")
public class PhotographyRentalApplication {
    public static void main(String[] args) {
        SpringApplication.run(PhotographyRentalApplication.class, args);
    }
}
