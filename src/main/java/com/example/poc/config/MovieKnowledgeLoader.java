package com.example.poc.config;



import lombok.RequiredArgsConstructor;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.boot.CommandLineRunner;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

/**
 * MovieKnowledgeLoader
 *
 * Loads the `movies.txt` resource at application startup and indexes documents into the configured VectorStore.
 * Current splitting strategy: split on blank lines ("\n\s*\n") to create documents.
 */
@Configuration
@RequiredArgsConstructor
public class MovieKnowledgeLoader {

    private final VectorStore vectorStore;

    @Bean
    CommandLineRunner loadMovies(){
        return args -> {
            Resource resource =
                    new ClassPathResource(
                            "movies.txt");
            String content =
                    resource.getContentAsString(
                            StandardCharsets.UTF_8);

            List<Document> docs =
                    Arrays.stream(content.split("\\n\\s*\\n"))
                            .map(Document::new)
                            .toList();

            vectorStore.add(docs);
//            vectorStore.add(
//                    List.of(
//                            new Document(content)
//                    )
//            );

            System.out.println(
                    "Loaded " + docs.size() + " documents");
        };
    }
}
