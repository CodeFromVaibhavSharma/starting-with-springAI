package com.example.poc;

import com.example.poc.config.TmdbProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

/**
 * Application entry point for the Spring AI learning project.
 *
 * <p>
 * This Spring Boot application wires example components that demonstrate Spring AI features
 * such as ChatClient usage, tools, RAG (vector store + embeddings), advisors, and chat memory.
 * Run this class to start the demo web application used by the project's controllers.
 * </p>
 */
@SpringBootApplication
@EnableConfigurationProperties(TmdbProperties.class)
public class PocApplication {

	public static void main(String[] args) {
		SpringApplication.run(PocApplication.class, args);
	}

}
