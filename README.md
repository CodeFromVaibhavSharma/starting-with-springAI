# Spring AI Learning POC — README

TL;DR

This repository is a compact learning playground for Spring AI concepts: ChatClient prompts, Tool calling, Structured Output mapping (.entity), Chat Memory, Advisors (QuestionAnswerAdvisor), VectorStore & Embeddings (RAG), and chunking. Use the REST endpoints under `/movies` and the test endpoints to exercise features.

Quick setup

- Java 21 and Maven wrapper are used. From the project root run:

```powershell
# set provider API key(s) in PowerShell (temporary, for the current session)
$env:OPENROUTER_API_KEY = "<your_openrouter_api_key_here>"
$env:TMDB_API_KEY = "<your_tmdb_api_key_here>"

# Build and run
.\mvnw -DskipTests spring-boot:run
```

Notes on secrets: the project reads provider configuration from `spring.ai.openai.api-key` and `tmdb.api-key`. In examples below we use environment-variable placeholders (do not commit real keys).

Table of Contents

- Endpoints & What they teach
- Tools (@Tool) and their payloads
- Structured Output (.entity) and DTOs
- Chat Memory
- Retrieval-Augmented Generation (RAG) & Vector Store
- Chunking / TokenTextSplitter
- Mermaid diagrams (Tool-calling, RAG chaining)
- Suggested learning exercises
- Troubleshooting & Next Steps
- File index


---

Endpoints & What they teach

All endpoints are under `MovieController` (`src/main/java/com/example/poc/controller/MovieController.java`) unless otherwise noted.

1) GET /movies/ask
- Concept: Basic ChatClient usage and tool attachment.
- Query params: `question` (string)
- Sample:

```bash
curl "http://localhost:8080/movies/ask?question=Recommend%20a%20sci-fi%20movie"
```

- What it teaches: how a prompt is constructed, `.tools(movieTool)` is attached and the model's raw text is returned via `.content()`.
- Implementation: `service/MovieChatService.ask(...)`.


2) GET /movies/chat
- Concept: Chat with memory (MessageChatMemoryAdvisor).
- Query params: `conversationId` (string), `message` (string)
- Sample:

```bash
curl "http://localhost:8080/movies/chat?conversationId=session-1&message=Hi%20there"
```

- What it teaches: attach `MessageChatMemoryAdvisor` scoped to `conversationId` and observe conversation continuity.
- Implementation: `service/MovieChatService.askWithMemory(...)`.


3) GET /movies/recommend
- Concept: Structured output mapping (.entity) — map model output to `MovieRecommendation` DTO.
- Query params: `conversationId`, `message`
- Response JSON shape (MovieRecommendation):

```json
{
  "title": "Interstellar",
  "genre": "Science Fiction",
  "reason": "Engaging story about space and family-friendly themes"
}
```

- Sample:

```bash
curl "http://localhost:8080/movies/recommend?conversationId=session-1&message=Recommend%20a%20family-friendly%20sci-fi%20movie"
```

- Implementation: `service/MovieChatService.recommend(...)` and DTO in `dto/MovieRecommendation.java`.


4) POST /movies/request
- Concept: Parameterized templates + structured output (.entity) + tools.
- Query param: `conversationId`
- JSON body (RecommendationRequest):

```json
{
  "genre": "Science Fiction",
  "audience": "family"
}
```

- Sample (PowerShell):

```powershell
$body = '{"genre":"Science Fiction","audience":"family"}'
Invoke-RestMethod -Method Post -Uri "http://localhost:8080/movies/request?conversationId=session-2" -Body $body -ContentType 'application/json'
```

- What it teaches: templated user messages `user(u -> u.text(...).param(...))` and DTO mapping with `.entity(...)`.
- Implementation: `service/MovieChatService.recommendWithRequest(...)`.


5) POST /movies/requestFromTool
- Concept: Tool-driven source-limiting (tool result decides behavior).
- Same payload as `/request`.
- What it teaches: use a tool that returns a `found` flag (`MovieToolWithErrorHandling`) and instruct the model to rely on tool outputs (source limiting).
- Implementation: `service/MovieChatService.recommendWithRequestWithSourceLimiting(...)`.


6) POST /movies/requestFromToolWithLLM
- Concept: Fail-safe tool usage — if tool reports not found, LLM can fallback and generate an answer.
- What it teaches: instructing the model to fallback to its own knowledge gracefully when tools fail.
- Implementation: `service/MovieChatService.recommendWithRequestWithLLMFailSafe(...)`.


7) POST /movies/requestFromToolStrict
- Concept: Strict tool-only mode with `OpenAiChatOptions.toolChoice("required")`.
- Behavior: if tool indicates not found, prompt instructs a deterministic NOT_FOUND JSON; model must not hallucinate.
- Implementation: `service/MovieChatService.recommendWithRequestWithSourceLimitingStrict(...)`.


8) GET /movies/askWithRag
- Concept: Manual RAG — call `vectorStore.similaritySearch(question)` and build prompt with retrieved docs.
- Query params: `question` (string)
- Sample:

```bash
curl "http://localhost:8080/movies/askWithRag?question=Who%20directed%20Interstellar%3F"
```

- What it teaches: direct vector store usage and how to construct a retrieval-aware prompt.
- Implementation: `service/MovieRagService.askWithRag(...)`.


9) GET /movies/askWithRagUpdated
- Concept: RAG with SearchRequest tuning — `topK` and `similarityThreshold`.
- Query params: `question`
- What it teaches: filtering low-confidence matches via `SearchRequest.similarityThreshold`.
- Implementation: `service/MovieRagService.askWithRagUpdated(...)` and `config/AdvisorConfig.java` for advisor defaults.


10) GET /movies/askWithRagAdvisor
- Concept: Attach `QuestionAnswerAdvisor` to prompt so advisor performs retrieval automatically.
- Query params: `question`
- Implementation: `service/MovieRagService.askWithRagAdvisor(...)` and `config/AdvisorConfig.questionAnswerAdvisor()`.


11) GET /movies/askWithRagAdvisorChaining
- Concept: Advisor chaining — `MessageChatMemoryAdvisor` + `QuestionAnswerAdvisor`.
- Query params: `question`, `conversationId`
- What it teaches: ordering advisors to combine memory + retrieved facts into the prompt.
- Implementation: `service/MovieRagService.askWithRagAdvisorChaining(...)`.


Test & utility endpoints (TestController)

- GET /test — simple ChatClient smoke test. (`controller/TestController.test()`)
- GET /env — prints environment variable value helpful to verify API key is available.
- GET /tmdb, /tmdb-test — demo TMDb client calls (`service/TmdbClient`).
- GET /rag-test — runs `vectorStore.similaritySearch(query)` directly (for debugging ingestion results).


Tools (methods annotated with `@Tool`)

Files: `src/main/java/com/example/poc/tool/*`

- `MovieTool.getMovie(String movieName)`
  - Description: returns a simple text description for demo. (Example tool that can be invoked by the model.)
  - Input: String (movieName)
  - Output: String (text)
  - Demonstrates tool calling and how model can request application code execution.
  - Used by: `MovieChatService` flows that attach `.tools(movieTool)`.

- `MovieToolWithErrorHandling.getMovieSafe(String movieName)`
  - Description: returns `MovieLookupResult` containing `found` boolean and `MovieInfo`.
  - Input: String (movieName)
  - Output: MovieLookupResult { found: boolean, movie: MovieInfo }
  - Demonstrates: returning structured tool outputs for the model to decide fallback behavior.
  - Used by: `recommendWithRequest*` flows.

- `MovieToolWithErrorHandlingStrict.getMovieSafe(String genre)`
  - Description: strict tool returning by genre (used by strict flows that require tool-first behavior).
  - Input: String (genre)
  - Output: MovieLookupResult
  - Demonstrates: strict source-limiting flows and deterministic NOT_FOUND JSON fallback.

Tool-choice patterns

- Soft behavior: use `MovieToolWithErrorHandling` and instruct the LLM to fallback to its knowledge if found=false.
- Strict behavior: set `OpenAiChatOptions.toolChoice("required")` and provide deterministic JSON fallback so `.entity(...)` deserialization is stable.


Structured Output (.entity)

- DTO examples live under `src/main/java/com/example/poc/dto`:
  - `RecommendationRequest` (input), `MovieRecommendation` (output), `MovieLookupResult`, `MovieInfo`, `MovieResult`, `MovieSearchResponse`.
- `.entity(MovieRecommendation.class)` maps the model output into the `MovieRecommendation` record.
- Best practices:
  - Use strict system prompts instructing the model to *only* return the JSON matching the DTO when expecting `.entity(...)`.
  - Provide deterministic fallback JSON when tool calls fail (see strict flow).


Chat Memory

- Bean: `src/main/java/com/example/poc/config/ChatMemoryConfig.java` returns a `MessageWindowChatMemory` backed by `InMemoryChatMemoryRepository` and `maxMessages(20)`.
- How to use: attach `MessageChatMemoryAdvisor.builder(chatMemory).conversationId(conversationId).build()` to your prompt.
- Behavior: stores a sliding window of per-conversation messages and injects them into prompts.


RAG & VectorStore

- VectorStore bean: `src/main/java/com/example/poc/config/RagConfig.java` uses `SimpleVectorStore.builder(embeddingModel)` (in-memory) to create `VectorStore`.
- Knowledge ingestion: `src/main/java/com/example/poc/config/MovieKnowledgeLoader.java` reads `src/main/resources/movies.txt`, splits on blank lines and `vectorStore.add(docs)`.
- Advisor: `src/main/java/com/example/poc/config/AdvisorConfig.java` creates a `QuestionAnswerAdvisor` with `SearchRequest.topK=1` and `similarityThreshold=0.8`.
- Querying: `MovieRagService` demonstrates both manual searches (`vectorStore.similaritySearch(...)`) and advisor-driven retrieval.


Chunking / Text Splitters

- `ChunkTestController` demonstrates `TokenTextSplitter` to split text into chunks and tune chunk size/overlap.
- Useful for preparing documents for embeddings and improving retrieval.


Mermaid diagrams

Tool-calling flow (prioritized)

```mermaid
sequenceDiagram
    participant User
    participant Controller
    participant Service
    participant ChatClient
    participant LLM
    participant Tool

    User->>Controller: POST /movies/request {...}
    Controller->>Service: recommendWithRequest(...)
    Service->>ChatClient: prompt().tools(MovieTool).user(...).call()
    ChatClient->>LLM: send prompt
    LLM->>Tool: call Tool.getMovie(...)
    Tool-->>LLM: tool result
    LLM-->>ChatClient: structured JSON
    ChatClient-->>Service: entity(MovieRecommendation)
    Service-->>Controller: return JSON
    Controller-->>User: HTTP 200 JSON
```

RAG chaining flow (prioritized)

```mermaid
sequenceDiagram
    participant User
    participant Controller
    participant Service
    participant MessageChatMemoryAdvisor
    participant QuestionAnswerAdvisor
    participant VectorStore
    participant ChatClient
    participant LLM

    User->>Controller: GET /movies/askWithRagAdvisorChaining?question=...&conversationId=cid
    Controller->>Service: askWithRagAdvisorChaining(question, cid)
    Service->>ChatClient: prompt().advisors(MemoryAdvisor(cid), QAAdvisor).call()
    ChatClient->>MessageChatMemoryAdvisor: request memory for cid
    ChatClient->>QuestionAnswerAdvisor: perform similarity search on VectorStore
    QuestionAnswerAdvisor->>VectorStore: similaritySearch(query)
    VectorStore-->>QuestionAnswerAdvisor: documents
    MessageChatMemoryAdvisor-->>ChatClient: memory
    QuestionAnswerAdvisor-->>ChatClient: retrieved docs
    ChatClient->>LLM: send combined context
    LLM-->>ChatClient: response
    ChatClient-->>Service: response
    Service-->>Controller: return response
```


Sample curl commands (PowerShell examples preferred)

Set env keys (PowerShell):

```powershell
$env:OPENROUTER_API_KEY = "<your_key_here>"
$env:TMDB_API_KEY = "<your_tmdb_key_here>"
```

Call a structured recommendation (POST /movies/request):

```powershell
$body = '{"genre":"Science Fiction","audience":"family"}'
Invoke-RestMethod -Method Post -Uri "http://localhost:8080/movies/request?conversationId=session-1" -Body $body -ContentType 'application/json'
```

Call RAG advisor chaining:

```bash
curl "http://localhost:8080/movies/askWithRagAdvisorChaining?question=Who%20directed%20Interstellar%3F&conversationId=session-1"
```

Call chunk test:

```bash
curl "http://localhost:8080/chunk-test-forced"
```


Learning exercises (step-by-step)

1) Quick smoke (10m)
- Goal: verify ChatClient is working.
- Run: GET `/test` (TestController).
- Observe: raw text returned, logs showing ChatClient call.
- Files: `controller/TestController.java`.

2) Structured recommendation (20m)
- Goal: produce structured DTO from the LLM.
- Run: POST `/movies/request` with `RecommendationRequest` JSON.
- Observe: JSON matching `MovieRecommendation` record. Check for `.entity` mapping success.
- Files: `service/MovieChatService.java`, `dto/MovieRecommendation.java`.

3) Tool calling & error handling (30m)
- Goal: exercise `MovieToolWithErrorHandling` and both fail-safe and strict flows.
- Run: `/movies/requestFromTool`, `/movies/requestFromToolWithLLM`, `/movies/requestFromToolStrict`.
- Observe: tool invocation (check console prints), different outputs when found=false, strict NOT_FOUND JSON behavior.
- Files: `tool/*`, `service/MovieChatService.java`.

4) Chat memory (20m)
- Goal: simulate multi-turn conversation using `conversationId`.
- Run a few `/movies/chat?conversationId=cid&message=...` calls.
- Observe: previous messages influence responses.
- Files: `config/ChatMemoryConfig.java`, `service/MovieChatService.java`.

5) RAG & Advisor chaining (40m)
- Goal: ingest knowledge and query with advisor chaining.
- Steps:
  - Confirm ingestion at startup (`MovieKnowledgeLoader` prints "Loaded N documents").
  - Query `/movies/askWithRag` and `/movies/askWithRagAdvisorChaining`.
- Observe: retrieved documents printed in logs and the LLM using only supplied context.
- Files: `config/MovieKnowledgeLoader.java`, `config/RagConfig.java`, `config/AdvisorConfig.java`, `service/MovieRagService.java`.


Troubleshooting & Next Steps

- If `.entity(...)` deserialization fails, add stricter system prompts to force JSON-only responses or provide deterministic fallback JSON.
- To persist vector embeddings, swap `SimpleVectorStore` for a persistent store (Pinecone, Weaviate, Milvus) implementing `VectorStore`.
- Increase `QuestionAnswerAdvisor` `topK` for higher recall or lower `similarityThreshold` for broader matches.


File index & quick pointers

- Controllers: `src/main/java/com/example/poc/controller/MovieController.java`, `TestController.java`, `ChunkTestController.java`
- Services: `src/main/java/com/example/poc/service/MovieChatService.java`, `MovieRagService.java`, `TmdbClient.java`
- Tools: `src/main/java/com/example/poc/tool/MovieTool.java`, `MovieToolWithErrorHandling.java`, `MovieToolWithErrorHandlingStrict.java`
- Config: `src/main/java/com/example/poc/config/RagConfig.java`, `AdvisorConfig.java`, `ChatMemoryConfig.java`, `MovieKnowledgeLoader.java`, `WebClientConfig.java`, `RestClientConfig.java`, `TmdbProperties.java`
- DTOs: `src/main/java/com/example/poc/dto/*`
- Resources: `src/main/resources/movies.txt`


Postman collection

- A Postman collection with example requests is available at `src/main/resources/SpringAI.postman_collection.json`.
- Import steps:
  1. Open Postman and choose Import -> File, then select `src/main/resources/SpringAI.postman_collection.json` from the project.
  2. Configure the collection variables (e.g., `baseUrl`, `OPENROUTER_API_KEY`, `TMDB_API_KEY`) in Collection > Variables.
  3. Run example requests (e.g., `GET /movies/ask`, `POST /movies/request`).

- Collection variables included:
  - `baseUrl` (default: `http://localhost:8080`)
  - `OPENROUTER_API_KEY` (empty placeholder)
  - `TMDB_API_KEY` (empty placeholder)

- Notes:
  - The collection uses environment variables within Postman; set them before running requests.
  - The collection file shipped with the project is located at `src/main/resources/SpringAI.postman_collection.json` and is intended for local testing. Update `baseUrl` to your running instance if different.


Contributing & Next steps

- Contributions and improvements are welcome via pull requests.
- Possible future additions:
  - Add rendered diagram images under `docs/` and reference them in this README.
  - Add unit tests that mock the `ChatClient` to validate structured output mapping (`.entity(...)`).
  - Add an optional ingestion script to re-index `movies.txt` and print similarity scores for debugging RAG quality.

License

This repository is provided for educational purposes. Review and adapt license and contribution guidelines as needed.
