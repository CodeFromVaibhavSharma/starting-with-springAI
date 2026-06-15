package com.example.poc.repo;

import com.example.poc.dto.MovieInfo;
import lombok.Getter;

import java.util.Map;

/**
 * DummyMovieRepo
 *
 * <p>In-memory static repository used by example tools in the demo project. Intended for testing
 * and local development; not for production use. Provides quick lookup maps by title and by genre.
 * </p>
 */
public class DummyMovieRepo {

    public static final Map<String, MovieInfo> MOVIES =
            Map.of(
                    "Interstellar",
                    new MovieInfo(
                            "Interstellar",
                            "Christopher Nolan",
                            8.7,
                            169,
                            "Science Fiction"
                    ),

                    "Inception",
                    new MovieInfo(
                            "Inception",
                            "Christopher Nolan",
                            8.8,
                            148,
                            "Science Fiction"
                    ),

                    "The Dark Knight",
                    new MovieInfo(
                            "The Dark Knight",
                            "Christopher Nolan",
                            9.0,
                            152,
                            "Action"
                    ),

                    "Frozen",
                    new MovieInfo(
                            "Frozen",
                            "Chris Buck & Jennifer Lee",
                            7.4,                            102,
                            "Animation"
                    )
            );

    public static final Map<String, MovieInfo> MOVIESBYGENRE =
            Map.of(
                    "Science Fiction",
                    new MovieInfo(
                            "Interstellar",
                            "Christopher Nolan",
                            8.7,
                            169,
                            "Science Fiction"
                    ),

                    "Comedy",
                    new MovieInfo(
                            "Dummy",
                            "Christopher Nolan",
                            8.8,
                            148,
                            "Science Fiction"
                    )


            );

}
