package com.example.poc.tool;

import com.example.poc.dto.MovieInfo;
import com.example.poc.dto.MovieLookupResult;
import com.example.poc.repo.DummyMovieRepo;
import com.example.poc.service.TmdbClient;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Service;

/**
 * MovieToolWithErrorHandling
 *
 * <p>
 * Tool variant that returns a {@link MovieLookupResult} indicating whether the lookup succeeded.
 * This pattern helps the LLM decide how to react to missing data (found=false) without throwing errors.
 * </p>
 */
@Service
@RequiredArgsConstructor
public class MovieToolWithErrorHandling {

    @Tool(description = "Get movie details with lookup status")
    public MovieLookupResult getMovieSafe(
            String movieName) {

        MovieInfo movie = DummyMovieRepo.MOVIES.get(movieName);

        return new MovieLookupResult(
                movie != null,
                movie
        );
    }
}
