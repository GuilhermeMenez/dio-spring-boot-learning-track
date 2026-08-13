# DIO Spring Boot - Final Project 05: Spring AI (budgeting)

## Introduction

This final module applies Spring AI in a budgeting API while preserving the same layered architecture used across the track.

The goal is to integrate AI capabilities without bypassing domain and use case boundaries.

## Code Context

The project processes voice commands to create and query financial transactions.

Primary flow:

1. The client uploads an audio file.
2. The audio is transcribed into text.
3. The model interprets the intent of the command.
4. The model executes a real application function (tool calling).
5. The use case creates or queries financial transactions.
6. A final answer is produced for the user, as text or as speech.

Every step is orchestrated by a single use case, `ProcessVoiceCommandUseCase`, so the flow is
readable in one place and testable without calling an external provider.

## Project Structure

- `src/main/java/dio/budgeting/domain`
  - Domain model and repository contract. `Transaction` validates its own invariants and stores
    the amount in cents.
- `src/main/java/dio/budgeting/application`
  - Use cases used by both REST and AI tool calling.
  - `port/` declares what the application needs from the outside world (`SpeechToTextPort`,
    `BudgetingAssistantPort`, `TextToSpeechPort`).
- `src/main/java/dio/budgeting/infrastructure`
  - HTTP adapters, JPA adapters, and the Spring AI adapters that implement the ports.

### Why ports

The use cases never import a provider type. Infrastructure implements the ports
(`TranscriptionModelSpeechToText`, `ChatClientBudgetingAssistant`, `TextToSpeechModelSynthesizer`),
so swapping providers or testing the whole flow with fakes touches no application code.

The one deliberate exception is `@Tool` / `@ToolParam` on the use cases: those annotations describe
the capability being exposed and are what make the use case reachable by the model.

## Endpoints

| Method | Path                        | Description                                             |
|--------|-----------------------------|---------------------------------------------------------|
| POST   | `/transactions`             | Creates a transaction from JSON (amount in cents).      |
| GET    | `/transactions/summary`     | Total spent and transaction count per category.         |
| GET    | `/transactions/{category}`  | Transactions of one category.                           |
| POST   | `/transactions/voice`       | Voice command in, `{transcript, answer}` JSON out.      |
| POST   | `/transactions/voice/speech`| Voice command in, MP3 answer out.                       |

`/transactions/summary` is a literal path, which Spring matches ahead of the `/{category}`
template — `TransactionControllerTest` guards that behaviour.

Errors are returned as RFC 9457 `ProblemDetail` documents by `ApiExceptionHandler`:

- `400` invalid input (missing audio part, unsupported audio format, invalid amount).
- `422` the audio was readable but carried no usable command.
- `413` the upload exceeded `spring.servlet.multipart.max-file-size`.

### Calling the voice endpoints

```bash
curl -X POST http://localhost:8080/transactions/voice \
  -F "file=@src/test/resources/audio/recording-1.m4a"

curl -X POST http://localhost:8080/transactions/voice/speech \
  -F "file=@src/test/resources/audio/recording-1.m4a" \
  --output answer.mp3
```

The MP3 response also carries `X-Transcript` and `X-Answer`. Header values must be ASCII, so both
are percent-encoded (decode with `decodeURIComponent`).

## Module-Specific Topics

### Speech-to-text

- `TranscriptionModelSpeechToText` adapts `TranscriptionModel` to `SpeechToTextPort`.
- The uploaded bytes are wrapped in a resource that keeps its file name, because the provider infers
  the audio format from it.
- Accepted formats are validated in `AudioInput` before any request is made, so a bad upload fails
  locally instead of costing a round trip.

### Tool calling

- `BudgetingAiConfiguration` builds the `ChatClient` bean: system prompt plus the use cases
  registered as tools. Wiring lives in configuration, not in a controller.
- Tools available to the model:
  - `persist-transaction` — records an expense.
  - `list-transactions-by-category` — lists expenses of one category.
  - `summarize-spending` — totals per category, for "how much did I spend" questions.
- `spring.ai.openai.chat.options.temperature=0` keeps intent detection and tool arguments stable.

### Money handling

Amounts are stored as a positive number of cents and only converted to a decimal value at the
boundaries (`TransactionOutput`). The system prompt and the `@ToolParam` description both instruct
the model to send cents, so "80 reais" arrives as `8000`.

### Text-to-speech

- `TextToSpeechModelSynthesizer` adapts `TextToSpeechModel` to `TextToSpeechPort`.
- The system prompt asks for short, speakable answers without markdown, since the text may be read
  aloud.

### Prompt design

`src/main/resources/prompts/system-message.st` maps spoken Portuguese to the domain: which verbs
imply recording versus querying, how to convert reais to cents, and which `Category` fits which kind
of establishment. It is loaded as UTF-8 explicitly so accents do not depend on the platform charset.

## Spring AI Documentation

- Spring AI Reference: https://docs.spring.io/spring-ai/reference/index.html
- ChatModel API: https://docs.spring.io/spring-ai/reference/api/chatmodel.html
- ChatClient API: https://docs.spring.io/spring-ai/reference/api/chatclient.html
- Tools API: https://docs.spring.io/spring-ai/reference/api/tools.html
- Audio Transcriptions API: https://docs.spring.io/spring-ai/reference/api/audio/transcriptions.html
- Audio Speech API: https://docs.spring.io/spring-ai/reference/api/audio/speech.html

## Shared Architecture References

Common architecture concepts are documented in the root README:

- [DDD layers](../README.md#ddd-layered-architecture)
- [Class vs record](../README.md#java-class-vs-java-record-in-domain-modeling)
- [Strong typed identifiers](../README.md#strong-typed-identifiers)
- [Repository pattern](../README.md#repository-pattern)
- [Use cases and Clean Architecture](../README.md#use-cases-and-clean-architecture)
- [Docker Compose support](../README.md#docker-compose-support-in-development)

## How to Run

Set your OpenAI API key:

```bash
export OPENAI_API_KEY="your_api_key_here"
```

Run the application (Docker Compose starts MySQL automatically):

```bash
./gradlew bootRun
```

## Tests

```bash
./gradlew test
```

The suite is split in two:

- Unit and web-slice tests (`*Test`) run offline. The ports are replaced by fakes or mocks, so no
  API key, Docker or MySQL is required.
- Provider integration tests (`*IT`) are annotated with
  `@EnabledIfEnvironmentVariable(named = "OPENAI_API_KEY")` and are skipped when the key is absent.
  `VoiceCommandFlowIT` walks the complete flow: audio in, transcription, tool execution, persisted
  transaction, spoken answer out.

`@SpringBootTest` runs under the `test` profile (`src/test/resources/application-test.properties`),
which points the datasource at in-memory H2 so the context boots without Docker.

## Notes

- Educational final project focused on AI plus architectural discipline.
- External provider integration tests may require active credentials.
