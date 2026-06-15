package com.example.poc.dto;

/**
 * Tool return type indicating whether the lookup succeeded and the found movie details.
 *
 * @param found whether the movie was found
 * @param movie the found movie information (null if not found)
 */
public record MovieLookupResult(boolean found,
                                MovieInfo movie) {
}
