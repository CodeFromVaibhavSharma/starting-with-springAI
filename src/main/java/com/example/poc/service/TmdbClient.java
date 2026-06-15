package com.example.poc.service;

import com.example.poc.config.TmdbProperties;
import com.example.poc.dto.MovieResult;
import com.example.poc.dto.MovieSearchResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.reactive.function.client.WebClient;

/**
 * TmdbClient
 *
 * <p>
 * Simple helper wrapping calls to The Movie Database (TMDb) API for demo purposes. The implementation
 * contains example methods showing both reactive {@link WebClient} usage and a RestClient-based fallback.
 * In production, handle errors, rate limits, and API key management securely.
 * </p>
 */
@Service
@RequiredArgsConstructor
public class TmdbClient {

    private final TmdbProperties tmdbProperties;
    private final WebClient tmdbWebClient;
    private final RestClient tmdbRestClient;

    @Autowired
    private ObjectMapper objectMapper;

    /**
     * Perform a simple reactive search using WebClient and map to {@link MovieResult}.
     * @param movieName movie query
     * @return first MovieResult matching the query
     */
    public MovieResult searchMovie(String movieName) {
        MovieSearchResponse response = tmdbWebClient.get()
                .uri(uriBuilder -> uriBuilder.path("/search/movie")
                        .queryParam("api_key", tmdbProperties.getApiKey())
                        .queryParam("query", movieName)
                        .build())
                .retrieve()
                .bodyToMono(MovieSearchResponse.class)
                .block();
        assert response != null;
        return response.results().getFirst();
    }


    public String searchMovieFromTMDB(String movie) {
   //   String query="https://api.themoviedb.org/3/search/movie?"+movie+"&api_key="+tmdbProperties.getApiKey();
        return RestClient.create()
                .get()
                .uri("https://api.themoviedb.org/3/search/movie?query=gravity&api_key=2de68fb4a6a05c3d1e12adf53c098a96")
                .retrieve()
                .body(String.class);
    }

}
