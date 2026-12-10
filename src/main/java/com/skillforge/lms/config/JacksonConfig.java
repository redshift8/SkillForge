package com.skillforge.lms.config;

import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.ZoneId;
import java.util.TimeZone;

@Configuration
public class JacksonConfig {
    @Bean
    public Jackson2ObjectMapperBuilderCustomizer almatyTimeZone() {
        return builder -> builder.timeZone(TimeZone.getTimeZone(ZoneId.of("Asia/Almaty")));
    }
}
