package com.example.poc.service;

import com.example.poc.dto.MovieRecommendation;
import com.example.poc.dto.RecommendationRequest;
import com.example.poc.tool.MovieTool;
import com.example.poc.tool.MovieToolWithErrorHandling;
import com.example.poc.tool.MovieToolWithErrorHandlingStrict;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.stereotype.Service;

/**
 * MovieChatService
 *
 * <p>
 * Service that demonstrates ChatClient-based conversational flows, tool calling, structured output mapping
 * and chat memory usage. This class shows multiple prompt patterns and safety modes (fail-safe vs strict).
 * </p>
 *
 * Key behaviors:
 * - Attach tools with `.tools(...)` for model-initiated tool calls.
 * - Attach advisors (e.g. MessageChatMemoryAdvisor) to include memory in the prompt.
 * - Use `.entity(...)` to map LLM output to DTOs for structured responses.
 */
@Service
@RequiredArgsConstructor
public class MovieChatService {

    private final ChatClient.Builder builder;
    private final MovieTool movieTool;
    private final ChatMemory chatMemory;
    private final MovieToolWithErrorHandling movieToolWithErrorHandling;

    private final MovieToolWithErrorHandlingStrict movieToolWithErrorHandlingStrict;

    /**
     * Simple chat flow that attaches a movie tool and returns raw content.
     */
    public String ask(String question){


        return builder.build()
                .prompt()
                .tools(movieTool)
                .user(question)
                .call()
                .content();
    }

    /**
     * simpleAsk
     *
     * <p>
     * A minimal chat flow that does NOT attach any tools. Use this to compare model behavior
     * when the application does not provide tool-call capabilities. The prompt is identical to
     * {@link #ask(String)} except no `.tools(...)` is used.
     * </p>
     *
     * @param question the user's natural-language question
     * @return the raw string response produced by the LLM
     */
    public String simpleAsk(String question) {
        return builder.build()
                .prompt()
                .user(question)
                .call()
                .content();
    }

    /**
     * Chat flow that includes conversation memory scoped by conversationId.
     */
    public String askWithMemory(String conversationId,String question){
        return builder.build()
                .prompt()
                .advisors(
                        MessageChatMemoryAdvisor.builder(chatMemory)
                                .conversationId(conversationId)
                                .build()
                )
                .tools(movieTool)
                .user(question)
                .call()
                .content();
    }

    /**
     * Recommendation flow returning a structured {@link MovieRecommendation} mapped via `.entity(...)`.
     * System prompt instructs the model to populate all fields and prefer family-friendly choices.
     */
    public MovieRecommendation recommend(String conversationId, String message) {
        return builder.build()
                .prompt()
                .system("""
            You are an expert movie recommendation assistant.

            Rules:
            - Populate all fields in the response..
            - Prefer family-friendly recommendations.
            - Use movie tools when required.
            - If uncertain, say so.
            """)
                .advisors(
                        MessageChatMemoryAdvisor.builder(chatMemory)
                                .conversationId(conversationId)
                                .build()
                )
                .tools(movieTool)
                .user(message)
                .call()
                .entity(MovieRecommendation.class);
    }

    /**
     * Parameterized recommendation flow that template-populates the user message and maps result to DTO.
     */
    public MovieRecommendation recommendWithRequest(
            String conversationId,
            RecommendationRequest request) {

        return builder.build()
                .prompt()
                .system("""
                You are an expert movie recommendation assistant.

                Recommend family-friendly movies unless requested otherwise.
                Populate all fields in the response.
                """)
                .advisors(
                        MessageChatMemoryAdvisor.builder(chatMemory)
                                .conversationId(conversationId)
                                .build()
                )
                .tools(movieTool)
                .user(u -> u
                        .text("""
                        Recommend a {genre} movie
                        for a {audience} audience.

                        Explain your recommendation.
                        """)
                        .param("genre", request.genre())
                        .param("audience", request.audience()))
                .call()
                .entity(MovieRecommendation.class);
    }

    /**
     * Recommendation where the tool must be used as the source of truth; instructs the model not to hallucinate.
     */
    public MovieRecommendation recommendWithRequestWithSourceLimiting(
            String conversationId,
            RecommendationRequest request) {

        return builder.build()
                .prompt()
                .system("""
                You are an expert movie recommendation assistant.

                Recommend family-friendly movies unless requested otherwise.
                Populate all fields in the response.
                Use MovieToolWithErrorHandling.
                        
                 
                If found=false:
                      - Do not generate movie recommendations.
                      - Inform the user that movie data could not be found.
                                  
                
                Never use your own knowledge
                """)
                .advisors(
                        MessageChatMemoryAdvisor.builder(chatMemory)
                                .conversationId(conversationId)
                                .build()
                )
                .tools(movieToolWithErrorHandling)
                .user(u -> u
                        .text("""
                        Recommend a {genre} movie
                        for a {audience} audience.

                        Explain your recommendation.
                        """)
                        .param("genre", request.genre())
                        .param("audience", request.audience()))
                .call()
                .entity(MovieRecommendation.class);
    }

    /**
     * Fail-safe mode: when the tool returns found=false, the model is instructed to use its own knowledge and continue.
     */
    public MovieRecommendation recommendWithRequestWithLLMFailSafe(
            String conversationId,
            RecommendationRequest request) {

        return builder.build()
                .prompt()
                .system("""
                You are an expert movie recommendation assistant.

                Recommend family-friendly movies unless requested otherwise.
                Populate all fields in the response.
                Use MovieToolWithErrorHandling.
                If found=false:
                        - Use your own movie knowledge.
                        - Do not mention tool failures.
                        - Continue providing a recommendation.
                
                """)
                .advisors(
                        MessageChatMemoryAdvisor.builder(chatMemory)
                                .conversationId(conversationId)
                                .build()
                )
                .tools(movieToolWithErrorHandling)
                .user(u -> u
                        .text("""
                        Recommend a {genre} movie
                        for a {audience} audience.

                        Explain your recommendation.
                        """)
                        .param("genre", request.genre())
                        .param("audience", request.audience()))
                .call()
                .entity(MovieRecommendation.class);
    }

    public MovieRecommendation recommendWithRequestWithOutLLMFailSafe(
            String conversationId,
            RecommendationRequest request) {

        return builder.build()
                .prompt()
                .system("""
                You are an expert movie recommendation assistant.

                Recommend family-friendly movies unless requested otherwise.
                Populate all fields in the response.
                Use MovieToolWithErrorHandling.
                If the tool returns found=false,
                        DO NOT call the tool again.
                        
                        Immediately return:
                        
                        {
                          "title":"NOT_FOUND",
                          "genre":"NOT_FOUND",
                          "reason":"Movie information unavailable"
                        }
                        
                
                Never use your own knowledge
                
                """)
                .advisors(
                        MessageChatMemoryAdvisor.builder(chatMemory)
                                .conversationId(conversationId)
                                .build()
                )
                .tools(movieToolWithErrorHandling)
                .user(u -> u
                        .text("""
                        Recommend a {genre} movie
                        for a {audience} audience.

                        Explain your recommendation.
                        """)
                        .param("genre", request.genre())
                        .param("audience", request.audience()))
                .call()
                .entity(MovieRecommendation.class);
    }

    /**
     * WARNING : Put LLM calls in infinite loop
     *
     * Strict tool-only mode: uses OpenAiChatOptions.toolChoice("required") so the LLM must use tool output,
     * and the system prompt provides a deterministic NOT_FOUND JSON in case the tool reports not found.
     */
    public MovieRecommendation recommendWithRequestWithSourceLimitingStrict(
            String conversationId,
            RecommendationRequest request) {

        return builder.build()
                .prompt()
                .options(
                OpenAiChatOptions.builder()
                        .toolChoice("required")
                        .build()
                )
                .system("""
                You are an expert movie recommendation assistant.

                Recommend family-friendly movies unless requested otherwise.
                Populate all fields in the response.
                Use MovieToolWithErrorHandling.

                        If the tool returns found=false,
                        DO NOT call the tool again.
                        
                        Immediately return:
                        
                        {
                          "title":"NOT_FOUND",
                          "genre":"NOT_FOUND",
                          "reason":"Movie information unavailable"
                        }
                        
                
                Never use your own knowledge
                """)
                .advisors(
                        MessageChatMemoryAdvisor.builder(chatMemory)
                                .conversationId(conversationId)
                                .build()
                )
                .tools(movieToolWithErrorHandlingStrict)
                .user(u -> u
                        .text("""
                        Recommend a {genre} movie
                        for a {audience} audience.

                        Explain your recommendation.
                        """)
                        .param("genre", request.genre())
                        .param("audience", request.audience()))
                .call()
                .entity(MovieRecommendation.class);
    }
}
