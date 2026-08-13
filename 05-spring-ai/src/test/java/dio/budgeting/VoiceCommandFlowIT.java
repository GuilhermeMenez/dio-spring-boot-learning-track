package dio.budgeting;

import dio.budgeting.application.ProcessVoiceCommandUseCase;
import dio.budgeting.application.SummarizeSpendingUseCase;
import dio.budgeting.application.input.AudioInput;
import dio.budgeting.domain.TransactionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ClassPathResource;
import org.springframework.test.context.ActiveProfiles;

import java.io.IOException;
import java.nio.file.Files;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Walks the whole voice flow against the real provider: audio in, transcription, intent detection,
 * tool execution against the database, and a spoken answer out.
 */
@SpringBootTest
@ActiveProfiles("test")
@EnabledIfEnvironmentVariable(named = "OPENAI_API_KEY", matches = ".+")
class VoiceCommandFlowIT {
    @Autowired
    ProcessVoiceCommandUseCase processVoiceCommandUseCase;

    @Autowired
    SummarizeSpendingUseCase summarizeSpendingUseCase;

    @Autowired
    TransactionRepository transactionRepository;

    private static AudioInput recording(String fileName) throws IOException {
        var resource = new ClassPathResource("audio/" + fileName);
        return new AudioInput(fileName, resource.getContentAsByteArray());
    }

    @Test
    void should_persistATransaction_when_theVoiceCommandDescribesAnExpense() throws IOException {
        var output = processVoiceCommandUseCase.execute(recording("recording-1.m4a"));

        System.out.println("transcript: " + output.transcript());
        System.out.println("answer: " + output.answer());

        assertThat(output.transcript()).isNotBlank();
        assertThat(output.answer()).isNotBlank();

        // Step 5: the model actually invoked the use case, so the expense is now stored.
        assertThat(transactionRepository.findAll())
                .as("the tool call must have persisted the expense")
                .isNotEmpty()
                .allSatisfy(transaction -> assertThat(transaction.getAmount()).isPositive());
    }

    @Test
    void should_answerAQuery_when_theCommandAsksForASummary() throws IOException {
        processVoiceCommandUseCase.execute(recording("recording-2.m4a"));

        var summary = summarizeSpendingUseCase.execute();

        assertThat(summary).isNotEmpty();
        assertThat(summary.getFirst().total()).isPositive();
    }

    @Test
    void should_produceSpeech_when_theAnswerIsRequestedAsAudio() throws IOException {
        var output = processVoiceCommandUseCase.executeAndSpeak(recording("recording-3.m4a"));

        assertThat(output.speech()).hasSizeGreaterThan(1024);

        var tempFile = Files.createTempFile("ANSWER_", ".mp3");
        Files.write(tempFile, output.speech());
        System.out.println("answer audio: " + tempFile.toAbsolutePath());
    }
}
