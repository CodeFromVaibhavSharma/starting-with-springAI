package com.example.poc.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

/**
 * WebClientConfig
 *
 * Provides a preconfigured WebClient bean with the TMDb base URL for demo calls.
 */
@Configuration
public class WebClientConfig {

    @Bean
    WebClient tmdbWebClient(){
        return WebClient.builder()
                .baseUrl("https://api.themoviedb.org/3")
                .build();
    }
}
