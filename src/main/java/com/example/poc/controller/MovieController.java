package com.example.poc.controller;

import com.example.poc.dto.MovieRecommendation;
import com.example.poc.dto.RecommendationRequest;
import com.example.poc.service.MovieChatService;
import com.example.poc.service.MovieRagService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller exposing endpoints that demonstrate chat, tools, and RAG flows.
 *
 * Endpoints are grouped under `/movies` and delegate to {@link MovieChatService} and {@link MovieRagService}.
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/movies")
public class MovieController {

    private final MovieChatService movieChatService;
    private final MovieRagService movieRagService;


    @GetMapping("/simpleAsk")
    public String simpleAsk(@RequestParam String question) {
        return movieChatService.simpleAsk(question);
    }
    /** Simple ask endpoint: returns raw model text. */
    @GetMapping("/ask")
    public String ask(@RequestParam String question) {
        return movieChatService.ask(question);
    }

    /** Chat endpoint demonstrating conversation memory (conversationId-based). */
    @GetMapping("/chat")
    public String chat(
            @RequestParam String conversationId,
            @RequestParam String message) {

        return movieChatService.askWithMemory(
                conversationId,
                message);
    }

    /** Recommendation endpoint returning structured DTO. */
    @GetMapping("/recommend")
    public MovieRecommendation recommend(
            @RequestParam String conversationId,
            @RequestParam String message) {

        return movieChatService.recommend(
                conversationId,
                message);
    }

    /** Parameterized recommendation request (templated user message). */
    @PostMapping("/request")
    public MovieRecommendation request(
            @RequestParam String conversationId,
            @RequestBody RecommendationRequest request) {

        return movieChatService.recommendWithRequest(
                conversationId,
                request);
    }

    /** Source-limiting tool example: instructs model to rely on tool results. */
    @PostMapping("/requestFromTool")
    public MovieRecommendation requestFromTool(
            @RequestParam String conversationId,
            @RequestBody RecommendationRequest request) {

        return movieChatService.recommendWithRequestWithSourceLimiting(
                conversationId,
                request);
    }

    /** LLM fail-safe example: model can fallback if tool reports not found. */
    @PostMapping("/requestFromToolWithLLM")
    public MovieRecommendation requestFromToolWithLLM(
            @RequestParam String conversationId,
            @RequestBody RecommendationRequest request) {

        return movieChatService.recommendWithRequestWithLLMFailSafe(
                conversationId,
                request);
    }
    @PostMapping("/requestFromToolWithoutLLMFallback")
    public MovieRecommendation requestFromToolWithoutLLMFallback(
            @RequestParam String conversationId,
            @RequestBody RecommendationRequest request) {

        return movieChatService.recommendWithRequestWithOutLLMFailSafe(
                conversationId,
                request);
    }
    /** Strict tool-required example: LLM must use tool outputs.
     *WARNING: This API goes in infinite loop with LLM as it needs tool for all calls but only one tool is provided */
    @PostMapping("/requestFromToolStrict")
    public MovieRecommendation requestFromToolStrict(
            @RequestParam String conversationId,
            @RequestBody RecommendationRequest request) {

        return movieChatService.recommendWithRequestWithSourceLimitingStrict(
                conversationId,
                request);
    }

    /** RAG examples (manual similarity search). */
    @GetMapping("/askWithRag")
    public String askWithRag(@RequestParam String question) {
        return movieRagService.askWithRag(question);
    }

    /** RAG example that uses a SearchRequest with threshold. */
    @GetMapping("/askWithRagUpdated")
    public String askWithRagUpdated(@RequestParam String question) {
        return movieRagService.askWithRagUpdated(question);
    }

    /** RAG advisor example: uses QuestionAnswerAdvisor to supply context. */
    @GetMapping("/askWithRagAdvisor")
    public String askWithRagAdvisor(@RequestParam String question) {
        return movieRagService.askWithRagAdvisor(question);
    }

    /** Advisor chaining example: memory + QA advisor. */
    @GetMapping("/askWithRagAdvisorChaining")
    public String askWithRagAdvisorChaining(@RequestParam String question , @RequestParam String conversationId) {
        return movieRagService.askWithRagAdvisorChaining(question, conversationId);
    }
}
