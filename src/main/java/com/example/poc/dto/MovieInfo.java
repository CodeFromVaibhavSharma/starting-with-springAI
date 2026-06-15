package com.example.poc.dto;

/**
 * Represents movie metadata used by tools and recommendations.
 *
 * @param title movie title
 * @param director director name
 * @param rating numeric rating (e.g., IMDb) or null when unknown
 * @param durationMinutes runtime in minutes
 * @param genre movie genre
 */
public record MovieInfo(String title,
                        String director,
                        Double rating,
                        Integer durationMinutes,
                        String genre) {
}
