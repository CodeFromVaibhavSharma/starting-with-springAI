package com.example.poc.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * TmdbProperties
 *
 * Binds configuration properties prefixed with `tmdb` (e.g. tmdb.apiKey).
 */
@ConfigurationProperties(prefix = "tmdb")
@Data
public class TmdbProperties {
    private String apiKey;
}
