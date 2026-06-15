package com.example.poc.controller;

import com.example.poc.dto.MovieResult;
import com.example.poc.service.TmdbClient;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;
import org.springframework.web.reactive.function.client.WebClient;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.stream.Collectors;

/**
 * Lightweight controller with smoke/end-to-end test endpoints used during development.
 *
 * Includes simple ChatClient invocation, environment variable check, and example TMDb calls.
 */
@RestController
@RequiredArgsConstructor
public class TestController {
    private final ChatClient.Builder chatClientBuilder;
    private  final TmdbClient tmdbClient;

    /** Simple ChatClient smoke test endpoint. */
    @GetMapping("/test")
    public String test() {
        return chatClientBuilder.build()
                .prompt()
                .user("Recommend a sci-fi movie")
                .call()
                .content();

    }

    /** Return environment variable used by the project (e.g. routing key). */
    @GetMapping("/env")
    public String env() {
        return System.getenv("OPENROUTER_API_KEY");
    }

    /** Proxy endpoint to the TMDb client. */
    @GetMapping("/tmdb")
    public String testTmdb(@RequestParam String movieName) {
            return tmdbClient.searchMovieFromTMDB(movieName);
    }
    @GetMapping("/google")
    public String google() {

        return WebClient.create()
                .get()
                .uri("https://www.google.com")
                .retrieve()
                .bodyToMono(String.class)
                .block();
    }

    @GetMapping("/tmdb-test")
    public String tmdbTest() {

        return WebClient.create()
                .get()
                .uri("https://api.themoviedb.org/3/configuration?api_key=2de68fb4a6a05c3d1e12adf53c098a96")
                .retrieve()
                .bodyToMono(String.class)
                .block();
    }

    @GetMapping("/tmdb-url")
    public String tmdbUrl() throws Exception {

        URL url = new URL(
                "https://api.themoviedb.org/3/search/movie?query=gravity&api_key=YOUR_KEY");

        HttpURLConnection connection =
                (HttpURLConnection) url.openConnection();

        connection.setRequestMethod("GET");

        try (BufferedReader reader =
                     new BufferedReader(
                             new InputStreamReader(
                                     connection.getInputStream()))) {

            return reader.lines()
                    .collect(Collectors.joining("\n"));
        }
    }

    private final VectorStore vectorStore;

    /** VectorStore test endpoint returning similarity search results. */
    @GetMapping("/rag-test")
    public String test(
            @RequestParam String query) {

        return vectorStore.similaritySearch(query)
                .toString();
    }


}
