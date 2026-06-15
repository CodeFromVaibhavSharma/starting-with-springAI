package com.example.poc.tool;

import com.example.poc.dto.MovieInfo;
import com.example.poc.dto.MovieLookupResult;
import com.example.poc.repo.DummyMovieRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Service;

/**
 * Strict variant of the movie tool intended for strict source-limiting demonstration.
 * Returns a {@link MovieLookupResult} found flag and movie by genre (used by strict flows).
 */
@Service
@RequiredArgsConstructor
public class MovieToolWithErrorHandlingStrict {

    @Tool(description = "Get movie details with lookup status")
    public MovieLookupResult getMovieSafe(
            String genre) {

        MovieInfo movie = DummyMovieRepo.MOVIESBYGENRE.get(genre);
        if (movie == null) {System.out.println("Get movie details with lookup status: " + movie.title());}else{
            System.out.println("No Result ");
        }

        return new MovieLookupResult(
                movie != null,
                movie
        );
    }
}
