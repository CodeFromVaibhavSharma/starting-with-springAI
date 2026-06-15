package com.example.poc.tool;

import com.example.poc.dto.MovieInfo;
import com.example.poc.dto.MovieLookupResult;
import com.example.poc.dto.MovieResult;
import com.example.poc.repo.*;
import com.example.poc.repo.DummyMovieRepo;
import com.example.poc.service.TmdbClient;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Service;

/**
 * MovieTool
 *
 * <p>
 * Example tool exposed to the model via {@link org.springframework.ai.tool.annotation.Tool}.
 * Tools let the LLM call into application code; here the tool returns movie information.
 * </p>
 */
@Service
@RequiredArgsConstructor
public class MovieTool {
private final TmdbClient tmdbClient;
    @Tool(description = "Get information about a movie")
    public String getMovie(String movieName){
        System.out.print("Tool called for : " + movieName);
        return  """
                Title: Interstellar
                Director: Christopher Nolan
                Rating: 8.7
                Duration: 169 minutes
                """;
    }

//    @Tool(description = "Get movie details from TMDb")
//    public String getMovie(String movieName) {
//
//        return tmdbClient.searchMovieFromTMDB(movieName);
//    }


//    @Tool(description = "Get movie details by title")
//    public MovieInfo getMovieByTitle(String movieName) {
//
//        MovieInfo movie = DummyMovieRepo.MOVIES.get(movieName);
//
//        if (movie == null) {
//            return null;
//        }
//
//        return movie;
//    }


}
