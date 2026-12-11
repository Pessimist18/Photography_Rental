package com.photography.rental.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

@Configuration
public class BusinessTimeConfig {

    @Bean
    public Clock businessClock(@Value("${app.time-zone:Asia/Shanghai}") String zoneId) {
        return Clock.system(ZoneId.of(zoneId));
    }
}
