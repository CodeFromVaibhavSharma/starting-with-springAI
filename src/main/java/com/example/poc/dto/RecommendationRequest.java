package com.example.poc.dto;

/**
 * DTO representing a recommendation request input.
 *
 * @param genre the requested movie genre (e.g., "sci-fi")
 * @param audience the intended audience (e.g., "family")
 */
public record RecommendationRequest(String genre,
                                    String audience) {
}
