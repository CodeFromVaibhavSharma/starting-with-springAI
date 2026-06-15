package com.example.poc.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

/**
 * RestClientConfig
 *
 * Provides a RestClient bean configured for TMDb API calls as an alternative to WebClient.
 */
@Configuration
public class RestClientConfig {

    @Bean
    RestClient tmdbRestClient() {
        return RestClient.builder().baseUrl("https://api.themoviedb.org/3/").build();
    }
}
