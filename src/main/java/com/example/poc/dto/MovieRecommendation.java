package com.example.poc.dto;

/**
 * Structured DTO returned by recommendation endpoints.
 *
 * @param title recommended movie title
 * @param genre movie genre
 * @param reason explanation provided by the model for the recommendation
 */
public record MovieRecommendation(
        String title,
        String genre,
        String reason
) {}