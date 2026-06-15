package com.example.poc.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Represents a partial TMDb movie search result used by the TMDb client.
 * Fields correspond to TMDb JSON response keys where applicable.
 *
 * @param id TMDb movie id
 * @param title movie title
 * @param overview short description
 * @param voteAverage average vote score
 * @param releaseDate release date string
 */
public record MovieResult(
        Long id,
        String title,
        String overview,
        @JsonProperty("vote_average")
        Double voteAverage,
        @JsonProperty("release_date")
        String releaseDate

) {
}
