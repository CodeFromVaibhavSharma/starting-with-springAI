package com.example.poc.config;

import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * AdvisorConfig
 *
 * Configures a QuestionAnswerAdvisor backed by the project's VectorStore. The advisor will execute
 * similarity searches using the provided SearchRequest and inject retrieved documents into prompts.
 */
@Configuration
@RequiredArgsConstructor
public class AdvisorConfig {

    private final VectorStore vectorStore;

    @Bean
    QuestionAnswerAdvisor questionAnswerAdvisor() {

        return QuestionAnswerAdvisor.builder(
                        vectorStore)
                .searchRequest(
                        SearchRequest.builder()
                                .topK(1)
                                .similarityThreshold(0.8)
                                .build()
                )
                .build();
    }
}
