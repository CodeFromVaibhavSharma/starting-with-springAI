package com.example.poc.dto;

import java.util.List;

public record MovieSearchResponse(
        List<MovieResult> results
) {
}
