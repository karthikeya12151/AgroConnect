package com.agroconnect.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class AiConfiguration {

    @Bean
    public RestClient.Builder aiRestClientBuilder() {
        return RestClient.builder();
    }
}
