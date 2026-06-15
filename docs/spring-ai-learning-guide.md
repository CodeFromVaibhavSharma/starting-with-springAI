# Spring AI Learning Guide — poc

TL;DR: This project is a compact Spring Boot demo that showcases Spring AI features: tool calling, structured output mapping, chat memory, advisors, retrieval-augmented generation (RAG) with an in-memory vector store, and embeddings.

Quick checklist

- [x] Overall architecture and wiring
- [x] Controllers and endpoints
- [x] Services and responsibilities
- [x] Tool calling implementation
- [x] Structured output implementation
- [x] Chat memory implementation
- [x] MessageChatMemoryAdvisor flow
- [x] QuestionAnswerAdvisor flow
- [x] RAG implementation and vector store setup
- [x] Embedding generation flow
- [x] Similarity search (topK and threshold) usage and tuning
- [x] Advisor chaining implementation
- [x] Mermaid sequence diagrams for key flows
- [x] Learning notes and key Spring AI concepts

Project entry points and where to look

- Main app: `src/main/java/com/example/poc/PocApplication.java`
- Configs: `src/main/java/com/example/poc/config/*` — `RagConfig.java`, `AdvisorConfig.java`, `ChatMemoryConfig.java`, `MovieKnowledgeLoader.java`
- Controllers: `src/main/java/com/example/poc/controller/*` — `MovieController.java`, `TestController.java`
- Services: `src/main/java/com/example/poc/service/*` — `MovieChatService.java`, `MovieRagService.java`, `TmdbClient.java`
- Tools: `src/main/java/com/example/poc/tool/*` — `MovieTool.java`, `MovieToolWithErrorHandling.java`, `MovieToolWithErrorHandlingStrict.java`
- DTOs: `src/main/java/com/example/poc/dto/*`
- Resources: `src/main/resources/movies.txt` (knowledge corpus)

1. Overall architecture

High-level components

- Web layer (REST controllers)
  - `MovieController` exposes endpoints for chat, recommendation and RAG examples.
  - `TestController` has quick smoke endpoints.
- Service layer
  - `MovieChatService`: main demonstration of ChatClient usage, tools, structured output and memory.
  - `MovieRagService`: demonstrates retrieval-augmented flows and advisor usage.
  - `TmdbClient`: example external API integration used by tools (partially commented).
- Tools
  - `MovieTool`, `MovieToolWithErrorHandling`, `MovieToolWithErrorHandlingStrict` annotated with `@Tool` to be callable by the model.
- RAG / Vector store
  - `RagConfig` builds an in-memory `SimpleVectorStore` that uses an injected `EmbeddingModel`.
  - `MovieKnowledgeLoader` populates the vector store from `movies.txt`.
- Memory & Advisors
  - `ChatMemoryConfig` provides a `MessageWindowChatMemory` bean.
  - `AdvisorConfig` builds a `QuestionAnswerAdvisor` wired to the `VectorStore`.

Design notes

- Beans are constructor-injected via Lombok's `@RequiredArgsConstructor`.
- Chat flows are constructed using `ChatClient.Builder` -> `.prompt()` -> chain (.system, .advisors, .tools, .user, .call / .entity).
- Structured output is produced by calling `.entity(Class)` on the prompt result which maps LLM output to DTOs.

2. Controllers and endpoints

Key endpoints in `MovieController` (path prefix `/movies`):

- GET `/movies/ask?question=` -> `MovieChatService.ask(question)`
  - Simple demonstration: tools attached, returns raw model text via `.content()`.
- GET `/movies/chat?conversationId=&message=` -> `MovieChatService.askWithMemory(conversationId, message)`
  - Shows MessageChatMemoryAdvisor usage.
- GET `/movies/recommend?conversationId=&message=` -> `MovieChatService.recommend(conversationId, message)`
  - Returns `MovieRecommendation` (structured mapping).
- POST `/movies/request` -> `MovieChatService.recommendWithRequest(conversationId, request)`
  - Demonstrates parameterized templates using `.user(u -> u.text(...).param("genre", ...))` and `.entity(...)`.
- POST `/movies/requestFromTool`, `/requestFromToolWithLLM`, `/requestFromToolStrict`
  - Variants showing tool error handling and strict tool-choice (`OpenAiChatOptions.toolChoice("required")`).
- GET `/movies/askWithRag`, `/askWithRagUpdated`, `/askWithRagAdvisor`, `/askWithRagAdvisorChaining` -> `MovieRagService` methods
  - Demonstrate direct vectorStore queries and advisor-driven flows.

`TestController` endpoints

- GET `/test` - quick ChatClient smoke test.
- GET `/tmdb` - shows TMDb client usage.
- GET `/env` - environment variable check.

3. Services and responsibilities

`MovieChatService` (see `src/main/java/com/example/poc/service/MovieChatService.java`)

- Responsibilities:
  - Build ChatClient prompts for different user flows.
  - Attach tools and advisors to prompts.
  - Produce both raw text responses (`.content()`) and structured DTOs (`.entity(...)`).
  - Demonstrate different safety/behavior modes (LLM fallback vs strict tool-only behavior).

- Representative flows:
  - ask(question): .tools(movieTool).user(question).call().content()
  - askWithMemory(conversationId, question): attaches `MessageChatMemoryAdvisor`.
  - recommend(...): adds `.system(...)` instructions and `.entity(MovieRecommendation.class)` to return DTO.
  - recommendWithRequestWithLLMFailSafe vs recommendWithRequestWithSourceLimitingStrict: differ in `.system` prompt and `OpenAiChatOptions` setting for `toolChoice`.

`MovieRagService` (see `src/main/java/com/example/poc/service/MovieRagService.java`)

- Responsibilities:
  - Demonstrates manual vector store usage via `vectorStore.similaritySearch(...)`.
  - Demonstrates advisor-based RAG using `QuestionAnswerAdvisor`.
  - Shows advisor chaining with `MessageChatMemoryAdvisor` + `QuestionAnswerAdvisor`.

- Representative methods:
  - askWithRag(question): pulls docs, builds a context string, and prompts the model with that context.
  - askWithRagAdvisor(question): attaches `questionAnswerAdvisor` to the prompt.
  - askWithRagAdvisorChaining(question, conversationId): chains `MessageChatMemoryAdvisor` with `questionAnswerAdvisor`.

4. Tool Calling implementation

Where tools are defined

- `src/main/java/com/example/poc/tool/MovieTool.java` — simple annotated tools returning string text.
- `.../MovieToolWithErrorHandling.java` — returns `MovieLookupResult` containing `found` boolean and `MovieInfo` to signal success/failure.
- `.../MovieToolWithErrorHandlingStrict.java` — strict variant keyed by genre.

How tools are exposed to LLM

- Tools are annotated with `@Tool(description = "...")` and Spring discovers them as beans.
- Service flows attach tools to the prompt with `.tools(movieTool)` or `.tools(movieToolWithErrorHandlingStrict)`.

Tool-choice and error strategies

- Soft/fallback behavior: use a tool that returns a `found=false` flag and instruct the LLM to fallback to its knowledge (see `recommendWithRequestWithLLMFailSafe`).
- Strict behavior: set `OpenAiChatOptions.builder().toolChoice("required")` and craft a system prompt instructing a structured NOT_FOUND JSON when tool returns not found (see `recommendWithRequestWithSourceLimitingStrict`).

5. Structured Output implementation

- DTO mapping is done by `.entity(MovieRecommendation.class)` on the result of `.call()` to map LLM output into Java objects.
- DTOs live in `src/main/java/com/example/poc/dto` e.g. `MovieRecommendation`, `MovieInfo`, `MovieLookupResult`, `MovieResult`.
- Prompt engineering: system messages instruct the model to "Populate all fields in the response" and to return JSON matching DTO shape — necessary to increase mapping success.
- Fail-safes: strict flows include precise fallback JSON to ensure `.entity(...)` can deserialize predictable output when tools fail.

6. Chat Memory implementation

- Bean: `ChatMemory` configured in `src/main/java/com/example/poc/config/ChatMemoryConfig.java`:

  - Returns a `MessageWindowChatMemory` using an `InMemoryChatMemoryRepository` and `.maxMessages(20)`.
  - In-memory storage: simple, good for demos, not durable across restarts.

- Usage:
  - Attach memory to prompts using `MessageChatMemoryAdvisor.builder(chatMemory).conversationId(conversationId).build()`.
  - This advisor makes the model see recent conversation history for a specific `conversationId`.

Notes on behavior

- `MessageWindowChatMemory` stores a sliding window of messages per conversation id (bounded by `maxMessages`).
- For production, swap repository implementation for persistence.

7. MessageChatMemoryAdvisor flow

Sequence (high-level):

1. Client calls REST endpoint -> Controller passes conversationId and message to service.
2. Service builds ChatClient prompt and adds `MessageChatMemoryAdvisor` with the same `conversationId`.
3. Chat client invokes advisors internally; the MessageChatMemoryAdvisor injects prior messages from memory into the prompt context.
4. LLM receives system + memory + user input and responds.
5. The advisor may also capture the new message into memory depending on implementation.

Where to look:
- `MovieChatService.askWithMemory` and `recommend*` methods.
- `ChatMemoryConfig` for memory bean.

8. QuestionAnswerAdvisor flow

What it does

- `QuestionAnswerAdvisor` is an advisor that runs a vector similarity search against the configured `VectorStore` and supplies retrieved documents as context to the model.

Wiring in the repo

- Created in `AdvisorConfig.questionAnswerAdvisor()` using:

```java
QuestionAnswerAdvisor.builder(vectorStore)
    .searchRequest(SearchRequest.builder().topK(1).similarityThreshold(0.8).build())
    .build();
```

Flow (high-level)

1. Prompt is constructed with `.advisors(questionAnswerAdvisor)`.
2. When the prompt executes, the advisor performs `vectorStore.similaritySearch(...)` with the configured `SearchRequest`.
3. Retrieved documents are added to the model's context; the LLM answers using the retrieved context.

Tuning:
- `topK` controls how many documents are returned. Higher `topK` increases recall but may add noise.
- `similarityThreshold` prevents low-confidence matches from being returned; increase to reduce hallucinations but risk missing partial matches.

9. RAG implementation

- Vector store bean: `RagConfig.vectorStore()` builds a `SimpleVectorStore` with an injected `EmbeddingModel`.
- Document ingestion: `MovieKnowledgeLoader` reads `resources/movies.txt`, creates `Document` objects, and calls `vectorStore.add(documents)`.
  - Embeddings for documents are generated when added (the `SimpleVectorStore` uses the `EmbeddingModel`).
- Querying:
  - Manual: `vectorStore.similaritySearch(question)` in `MovieRagService.askWithRag()`.
  - Advisor-driven: `QuestionAnswerAdvisor` uses `vectorStore` with `SearchRequest` tuning.

10. Vector Store setup

- Implementation used: `SimpleVectorStore` (in-memory) configured in `RagConfig`.
- Dependency injection: `EmbeddingModel` bean is injected by Spring (provided by the Spring AI autoconfig when the platform is configured with a provider).
- Limitations: `SimpleVectorStore` is ephemeral — suitable for demos only.

How to swap to production stores:
- Implement/plug a `VectorStore` backed by Pinecone, Milvus, Weaviate, or another persistent vector DB.
- Ensure the same `VectorStore` API (`add`, `similaritySearch`) is satisfied.

11. Embedding generation flow

- `EmbeddingModel` is the abstraction for generating embeddings.
- In this project, embeddings are requested by the `SimpleVectorStore` when `add()` is called during `MovieKnowledgeLoader` startup.
- `MovieKnowledgeLoader` splits `movies.txt` into documents (current split is based on blank-line or whole-file semantics) and calls `vectorStore.add(docs)`.
- Considerations:
  - Chunking: split long documents into semantic chunks to preserve context in embeddings.
  - Cost: embedding calls are billable; batch embeddings where possible.

12. Similarity Search, topK and Threshold usage

Examples in repo

- `AdvisorConfig` sets `topK(1)` and `similarityThreshold(0.8)` for `QuestionAnswerAdvisor`.
- `MovieRagService.askWithRagUpdated` shows `SearchRequest.builder().topK(1).similarityThreshold(0.8).build()` used directly with `vectorStore.similaritySearch(...)`.

Trade-offs

- topK: 1 is conservative and gives a single high-precision result. Consider 3-5 for higher recall when answers require multiple documents.
- similarityThreshold: 0.8 is strict; lower the threshold to return more results at the cost of relevance.

13. Advisor chaining implementation

- Example chain in `MovieRagService.askWithRagAdvisorChaining(question, conversationId)`:

```java
.advisors(
    MessageChatMemoryAdvisor.builder(chatMemory).conversationId(conversationId).build(),
    questionAnswerAdvisor
)
```

- Ordering effect: advisors run and contribute content to the prompt. Memory provides conversation history; QA advisor adds retrieval context.
- Use case: memory keeps personalization/previous messages while QA advisor injects factual context from the knowledge base.

14. Mermaid sequence diagrams

Embed these Mermaid diagrams directly into markdown so they render in VS Code / GitHub when supported.

Diagram 1 — Simple chat (no memory, no tools)

```mermaid
sequenceDiagram
    participant User
    participant Controller
    participant Service
    participant ChatClient
    participant LLM

    User->>Controller: GET /movies/ask?question=...
    Controller->>Service: ask(question)
    Service->>ChatClient: build().prompt().user(...).call()
    ChatClient->>LLM: send prompt
    LLM-->>ChatClient: model response
    ChatClient-->>Service: content()
    Service-->>Controller: return response
    Controller-->>User: HTTP 200 text
```

Diagram 2 — Chat with MessageChatMemoryAdvisor

```mermaid
sequenceDiagram
    participant User
    participant Controller
    participant Service
    participant MessageChatMemoryAdvisor
    participant ChatClient
    participant LLM

    User->>Controller: GET /movies/chat?conversationId=cid&message=...
    Controller->>Service: askWithMemory(cid, message)
    Service->>ChatClient: prompt().advisors(MessageChatMemoryAdvisor(cid)).user(...).call()
    ChatClient->>MessageChatMemoryAdvisor: request memory for cid
    MessageChatMemoryAdvisor-->>ChatClient: recent messages
    ChatClient->>LLM: send system + memory + user
    LLM-->>ChatClient: response
    ChatClient-->>Service: content()
    Service-->>Controller: return response
```

Diagram 3 — Tool calling (with structured output)

```mermaid
sequenceDiagram
    participant User
    participant Controller
    participant Service
    participant ChatClient
    participant LLM
    participant Tool

    User->>Controller: POST /movies/request {genre, audience}
    Controller->>Service: recommendWithRequest(...)
    Service->>ChatClient: prompt().tools(MovieTool).user(template).call().entity(MovieRecommendation)
    ChatClient->>LLM: send prompt (may invoke tool)
    LLM->>Tool: call tool.getMovie(...)  
    Tool-->>LLM: tool result (string or DTO)
    LLM-->>ChatClient: structured JSON
    ChatClient-->>Service: entity(MovieRecommendation)
    Service-->>Controller: return MovieRecommendation
    Controller-->>User: HTTP 200 application/json
```

Diagram 4 — RAG ingestion + query (simplified)

```mermaid
sequenceDiagram
    participant Startup
    participant MovieKnowledgeLoader
    participant VectorStore
    participant EmbeddingModel

    Startup->>MovieKnowledgeLoader: start
    MovieKnowledgeLoader->>VectorStore: add(documents)
    VectorStore->>EmbeddingModel: embed(document texts)
    EmbeddingModel-->>VectorStore: embeddings stored

    participant User
    participant Controller
    participant Service
    participant QuestionAnswerAdvisor
    participant LLM

    User->>Controller: GET /movies/askWithRag?question=...
    Controller->>Service: askWithRag(question)
    Service->>VectorStore: similaritySearch(question)
    VectorStore-->>Service: documents
    Service->>ChatClient: prompt(system + context).user(question).call()
    ChatClient->>LLM: send prompt with retrieved context
    LLM-->>ChatClient: response
```

Diagram 5 — Advisor chaining (memory + QA)

```mermaid
sequenceDiagram
    participant User
    participant Controller
    participant Service
    participant MessageChatMemoryAdvisor
    participant QuestionAnswerAdvisor
    participant ChatClient
    participant LLM

    User->>Controller: GET /movies/askWithRagAdvisorChaining?question=...&conversationId=cid
    Controller->>Service: askWithRagAdvisorChaining(question, cid)
    Service->>ChatClient: prompt().advisors(MemoryAdvisor(cid), QAAdvisor).call()
    ChatClient->>MessageChatMemoryAdvisor: request memory for cid
    ChatClient->>QuestionAnswerAdvisor: perform similarity search
    MessageChatMemoryAdvisor-->>ChatClient: memory
    QuestionAnswerAdvisor-->>ChatClient: retrieved docs
    ChatClient->>LLM: send combined context
    LLM-->>ChatClient: response
    ChatClient-->>Service: response
    Service-->>Controller: return response
```

15. Learning notes and key Spring AI concepts demonstrated

Core concepts demonstrated

- ChatClient builder pattern and prompt DSL (.system, .user, .tools, .advisors, .call(), .entity()).
- Tool calling: exposing Java methods as tools via `@Tool`, handling tool results and errors via DTOs.
- Structured output mapping from LLM -> Java DTOs using `.entity(...)`.
- Chat memory: `MessageWindowChatMemory` + `InMemoryChatMemoryRepository` + `MessageChatMemoryAdvisor`.
- Advisors: `QuestionAnswerAdvisor` for retrieval, chaining multiple advisors for richer context.
- RAG: ingest documents, generate embeddings, store in `VectorStore`, and retrieve with `similaritySearch`.
- Embeddings: `EmbeddingModel` injection; embedding generation on document addition.

Gotchas & tips

- For reliable `.entity(...)` mapping, craft strict system prompts and provide examples or fallback JSON in strict flows.
- `toolChoice("required")` forces tool-first behavior; pair with clear system instructions to avoid hallucination.
- In-memory vector stores / chat memory are great for demos but not durable.
- Tune `topK` and `similarityThreshold` depending on corpus size and desired recall/precision tradeoff.
- Always log retrieved docs and similarity scores when debugging RAG quality.

Next experiments / exercises

- Swap `SimpleVectorStore` for a persistent vector DB (Pinecone, Weaviate, Milvus) and compare retrieval latency/quality.
- Add chunking with overlap in `MovieKnowledgeLoader` to improve retrieval of long entries.
- Add unit tests that mock ChatClient and test DTO mapping for `.entity(...)` flows.
- Add logging for advisor results and tool invocation counts to better understand model/tool interactions.

16. Appendix — file & symbol index

- Configs:
  - `src/main/java/com/example/poc/config/RagConfig.java` (vector store bean)
  - `src/main/java/com/example/poc/config/AdvisorConfig.java` (questionAnswerAdvisor bean)
  - `src/main/java/com/example/poc/config/ChatMemoryConfig.java` (chat memory bean)
  - `src/main/java/com/example/poc/config/MovieKnowledgeLoader.java` (knowledge ingestion)
- Controllers: `src/main/java/com/example/poc/controller/MovieController.java`, `TestController.java`
- Services: `src/main/java/com/example/poc/service/MovieChatService.java`, `MovieRagService.java`, `TmdbClient.java`
- Tools: `src/main/java/com/example/poc/tool/MovieTool.java`, `MovieToolWithErrorHandling.java`, `MovieToolWithErrorHandlingStrict.java`
- DTOs: `src/main/java/com/example/poc/dto/*`

Requirements coverage

- All requested sections are included in this document. Code references point to the actual source files in the repo.

If you'd like:

- I can extract and embed selected short code snippets from the listed source files for each section (option: include 2–3 focused examples).
- I can render these Mermaid diagrams to PNG/SVG files and add them to the repo (requires a rendering tool).

---

Generated on: 2026-06-11

