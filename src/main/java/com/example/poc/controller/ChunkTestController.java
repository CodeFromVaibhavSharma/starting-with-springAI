package com.example.poc.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.ai.document.Document;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.transformer.splitter.TextSplitter;

/**
 * Quick endpoints demonstrating text chunking using TokenTextSplitter.
 *
 * Useful for experimenting with document chunk sizes and overlap when preparing data for embeddings.
 */
@RestController
@RequiredArgsConstructor
public class ChunkTestController {

    @GetMapping("/chunk-test")
    public List<String> chunk() {
   // Input Size < Chunk Size = 1 chunk
        String text = """
                Interstellar is a science fiction movie.
                Directed by Christopher NolanA.

                Inception is another science fiction movie.
                Directed by Christopher NolanK.

                Frozen is an animation movie.
                Directed by Jennifer Lee2.
                """;

        TokenTextSplitter splitter =
                new TokenTextSplitter();

        List<Document> chunks =
                splitter.split(
                        List.of(
                                new Document(text)
                        )
                );

        return chunks.stream()
                .map(Document::getText)
                .toList();
    }

    @GetMapping("/chunk-test-forced")
    public List<String> chunkForced() {

        String text = """
            Interstellar is a science fiction movie.
            Directed by Christopher NolanA.

            Inception is another science fiction movie.
            Directed by Christopher NolanK.

            Frozen is an animation movie.
            Directed by Jennifer Lee2.
            """.repeat(20);

        TokenTextSplitter splitter =
                new TokenTextSplitter(
                        100,   // chunk size
                        20,    // overlap
                        5,
                        10000,
                        true
                );

        List<Document> chunks =
                splitter.split(
                        List.of(
                                new Document(text)
                        )
                );

        System.out.println(
                "Chunk count = "
                        + chunks.size());

        return chunks.stream()
                .map(Document::getText)
                .toList();
    }
}
