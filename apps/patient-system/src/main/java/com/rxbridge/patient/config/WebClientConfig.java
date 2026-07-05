package com.rxbridge.patient.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class WebClientConfig {

    @Bean
    public WebClient dispensingSystemWebClient(
            @Value("${rxbridge.dispensing-system.base-url}") String baseUrl,
            @Value("${rxbridge.internal-api-key}") String internalApiKey) {
        return WebClient.builder()
                .baseUrl(baseUrl)
                .defaultHeader("X-Internal-Api-Key", internalApiKey)
                .build();
    }
}
