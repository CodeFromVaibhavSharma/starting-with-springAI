package com.example.poc.config;

import lombok.RequiredArgsConstructor;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SimpleVectorStore;

/**
 * RagConfig
 *
 * Provides a SimpleVectorStore bean backed by the project's configured {@link EmbeddingModel}.
 * The SimpleVectorStore is an in-memory vector store used for demo purposes and for the QuestionAnswerAdvisor.
 */
@Configuration
@RequiredArgsConstructor
public class RagConfig {
    private final EmbeddingModel embeddingModel;

    @Bean
    public VectorStore vectorStore() {
        return SimpleVectorStore.builder(embeddingModel)
                .build();
    }
}
