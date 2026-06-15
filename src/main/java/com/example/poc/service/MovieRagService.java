package com.example.poc.service;

import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.document.Document;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;

import java.util.List;
import java.util.stream.Collectors;

/**
 * MovieRagService
 *
 * <p>
 * Service demonstrating Retrieval-Augmented Generation (RAG) and advisor patterns with Spring AI:
 * - Direct vector store queries via {@link VectorStore#similaritySearch(String)} and via {@link SearchRequest}.
 * - Advisor-driven retrieval using {@link QuestionAnswerAdvisor}.
 * - Advisor chaining combining chat memory (via {@link MessageChatMemoryAdvisor}) and retrieval advisor.
 * - Prompt construction via {@link ChatClient.Builder#build()} -> prompt() -> call().
 * </p>
 *
 * Key responsibilities:
 * - Query the vector store for documents related to a question.
 * - Build a deterministic prompt instructing the model to only use supplied context.
 * - Demonstrate advisor usage and chaining so the LLM receives retrieved context and/or memory.
 *
 * Notes:
 * - This class is a demo / learning aid. The vector store used in the project is an in-memory {@code SimpleVectorStore}.
 * - The code logs retrieved documents and metadata to stdout for debugging RAG quality.
 */
@RequiredArgsConstructor
@Service
public class MovieRagService {
    /**
     * Builder for ChatClient. Used to construct prompts and call the LLM.
     */
    private final ChatClient.Builder builder;

    /**
     * VectorStore holds documents and their embeddings and supports similarity searches.
     */
    private final VectorStore vectorStore;

    /**
     * Advisor that performs retrieval and packages results for the chat prompt.
     */
    private final QuestionAnswerAdvisor questionAnswerAdvisor;

    /**
     * ChatMemory used when chaining with memory advisors to provide conversation context.
     */
    private final ChatMemory chatMemory;

    /**
     * askWithRag
     *
     * <p>
     * Demonstrates a simple RAG flow:
     * 1) Run a free-form similaritySearch using the raw question (vectorStore.similaritySearch(question)).
     * 2) Log retrieved documents for debugging.
     * 3) Re-run a search using an explicit {@link SearchRequest} (here topK=1).
     * 4) Build a prompt with a strict system instruction telling the LLM to "Use ONLY the supplied context".
     * 5) Supply the retrieved document text as `Context:` in the user message and return the model's content.
     * </p>
     *
     * Important behavior:
     * - The method sets `temperature` to 0.0 to favor deterministic responses.
     * - The method expects {@code vectorStore.similaritySearch(...)} to return a non-null {@code List<Document>}.
     *
     * @param question the user's natural-language question to be answered from the knowledge base
     * @return the raw string response produced by the LLM (via ChatClient.content())
     */
    public String askWithRag(String question) {
        // Perform an initial similarity search (convenience call). Useful to inspect default behavior.
        List<Document> docs = vectorStore.similaritySearch(question);

        // Debug/log: number of retrieved docs from the convenience similaritySearch call
        System.out.println(
                "Retrieved docs count similaritySearch  = "
                        + docs.size());

        // Log the retrieved document texts for diagnosis (can be removed in production)
        docs.forEach(doc ->
                System.out.println(
                        "---similaritySearch--\n"
                                + doc.getText()));

        // Re-run search with an explicit SearchRequest to control topK and other parameters.
        docs =
                vectorStore.similaritySearch(
                        SearchRequest.builder()
                                .query(question)
                                .topK(1) // conservative: return the single best match
                                .build()
                );

        // Debug/log: number of retrieved docs from the SearchRequest-based search
        System.out.println(
                "Retrieved docs count SearchRequest  = "
                        + docs.size());

        // Log the result texts for diagnosis
        docs.forEach(doc ->
                System.out.println(
                        "---SearchRequest--\n"
                                + doc.getText()));
        String context = docs.stream().map(Document::getText).collect(Collectors.joining("\n"));
        return builder.build().prompt()
                .options(
                        OpenAiChatOptions.builder()
                                .temperature(0.0)
                                .build()
                )
                .system("""
                        You are a retrieval assistant.
                        
                        Use ONLY the supplied context.
                        Do not use external knowledge.
                        Do not correct spelling.
                        Do not normalize names.
                        
                        Answer using information from the context.
                        
                        If the information needed to answer is missing from the context,
                        respond with:
                        I don't know.
                        """)
                .user("""
                        Context:
                        %s
                        
                        Question:
                        %s
                        """
                        .formatted(
                                context,
                                question))
                .call()
                .content();

    }

    /**
     * askWithRagUpdated
     *
     * <p>
     * Similar to askWithRag but demonstrates using a SearchRequest with additional filters (e.g. similarity threshold)
     * to filter out low-confidence matches. Here {@code topK=1} and a threshold of 0.8 are used in the call site.
     * </p>
     *
     * <p>
     * The method logs document metadata and uses the same strict system prompt pattern as askWithRag.
     * </p>
     *
     * @param question the user's question to answer from the KB
     * @return the LLM's raw text response
     */
    public String askWithRagUpdated(String question) {
        // Search the vector store with a similarity threshold to reduce low-confidence matches.
        List<Document> docs =
                vectorStore.similaritySearch(
                        SearchRequest.builder()
                                .query(question)
                                .topK(1) // still conservative: single best match
                                .similarityThreshold(0.8) // filter weaker matches
                                .build()
                );

        System.out.println(
                "Retrieved docs count SearchRequest  = "
                        + docs.size());

        // Log metadata (e.g. source or other fields) to help evaluate which documents were returned.
        docs.forEach(doc ->
                System.out.println(
                        "---Docs Metadata :--\n"
                                + doc.getMetadata()));
        String context = docs.stream().map(Document::getText).collect(Collectors.joining("\n"));
        return builder.build().prompt()
                .options(
                        OpenAiChatOptions.builder()
                                .temperature(0.0)
                                .build()
                )
                .system("""
                        You are a retrieval assistant.
                        
                        Use ONLY the supplied context.
                        Do not use external knowledge.
                        Do not correct spelling.
                        Do not normalize names.
                        
                        Answer using information from the context.
                        
                        If the information needed to answer is missing from the context,
                        respond with:
                        I don't know.
                        """)
                .user("""
                        Context:
                        %s
                        
                        Question:
                        %s
                        """
                        .formatted(
                                context,
                                question))
                .call()
                .content();

    }

    /**
     * askWithRagAdvisor
     *
     * <p>
     * Demonstrates using {@link QuestionAnswerAdvisor} as an advisor attached to the prompt instead of manually
     * calling the vector store. The advisor executes the configured search request and injects retrieved context
     * into the LLM prompt automatically.
     * </p>
     *
     * @param question the user's question
     * @return the LLM's raw text response
     */
    public String askWithRagAdvisor(String question) {

        // Build a prompt that delegates retrieval to the QuestionAnswerAdvisor.
        // The advisor is configured in `AdvisorConfig` with topK and similarityThreshold.
        return builder.build()
                .prompt()
                .advisors(
                        questionAnswerAdvisor
                )
                .system("""
                    You are a retrieval assistant.

                    Use ONLY the supplied context.
                    Do not use external knowledge.
                    Do not correct spelling.
                    Do not normalize names.

                    If the answer is not in the context,
                    say:
                    I don't know.
                    """)
                .user(question)
                .call()
                .content();
    }

    /**
     * askWithRagAdvisorChaining
     *
     * <p>
     * Demonstrates advisor chaining: both conversation memory and retrieval are provided to the model.
     * The chain order here first requests conversation memory and then retrieval results, but advisor implementations
     * decide how they contribute content to the final prompt.
     * </p>
     *
     * <p>
     * Typical use-case: reuse {@code conversationId}-scoped memory for personalization/history while also supplying
     * factual context from the vector store. This reduces hallucination by providing relevant docs plus the chat history.
     * </p>
     *
     * @param question the user's question
     * @param conversationId the identifier used by {@link MessageChatMemoryAdvisor} to fetch per-conversation history
     * @return the LLM's raw text response
     */
    public String askWithRagAdvisorChaining(String question, String conversationId) {

        // Attach both a MessageChatMemoryAdvisor (for conversation history) and the QA advisor (for retrieval).
        return builder.build()
                .prompt()
                .advisors(
                        MessageChatMemoryAdvisor.builder(chatMemory)
                                .conversationId(conversationId)
                                .build(),
                        questionAnswerAdvisor
                )
                .system("""
                    You are a retrieval assistant.

                    Use ONLY the supplied context.
                    Do not use external knowledge.
                    Do not correct spelling.
                    Do not normalize names.

                    If the answer is not in the context,
                    say:
                    I don't know.
                    """)
                .user(question)
                .call()
                .content();
    }
}

