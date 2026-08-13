package dio.budgeting.application;

import dio.budgeting.application.exception.UnintelligibleAudioException;
import dio.budgeting.application.input.AudioInput;
import dio.budgeting.application.port.BudgetingAssistantPort;
import dio.budgeting.application.port.SpeechToTextPort;
import dio.budgeting.application.port.TextToSpeechPort;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Exercises the voice flow with fake ports, so no provider credentials are required.
 */
class ProcessVoiceCommandUseCaseTest {
    private static final AudioInput AUDIO =
            new AudioInput("recording.m4a", "fake-audio".getBytes(StandardCharsets.UTF_8));

    @Test
    void should_transcribeThenAskTheAssistant_when_audioIsProcessed() {
        var prompts = new ArrayList<String>();
        var useCase = new ProcessVoiceCommandUseCase(
                audio -> "  Gastei 80 reais no mercado  ",
                userMessage -> {
                    prompts.add(userMessage);
                    return "Registrei 80 reais em GROCERIES: mercado.";
                },
                text -> new byte[0]);

        var output = useCase.execute(AUDIO);

        assertThat(prompts).containsExactly("Gastei 80 reais no mercado");
        assertThat(output.transcript()).isEqualTo("Gastei 80 reais no mercado");
        assertThat(output.answer()).isEqualTo("Registrei 80 reais em GROCERIES: mercado.");
    }

    @Test
    void should_synthesizeTheAnswer_when_speechIsRequested() {
        var synthesized = new ArrayList<String>();
        var useCase = new ProcessVoiceCommandUseCase(
                audio -> "Quanto gastei no mercado?",
                userMessage -> "Você gastou 80 reais em GROCERIES.",
                text -> {
                    synthesized.add(text);
                    return "mp3".getBytes(StandardCharsets.UTF_8);
                });

        var output = useCase.executeAndSpeak(AUDIO);

        assertThat(synthesized).containsExactly("Você gastou 80 reais em GROCERIES.");
        assertThat(output.speech()).isEqualTo("mp3".getBytes(StandardCharsets.UTF_8));
        assertThat(output.answer()).isEqualTo("Você gastou 80 reais em GROCERIES.");
    }

    @Test
    void should_fail_when_audioProducesNoTranscript() {
        SpeechToTextPort silence = audio -> "   ";
        BudgetingAssistantPort assistant = userMessage -> "never reached";
        TextToSpeechPort textToSpeech = text -> new byte[0];

        var useCase = new ProcessVoiceCommandUseCase(silence, assistant, textToSpeech);

        assertThatThrownBy(() -> useCase.execute(AUDIO))
                .isInstanceOf(UnintelligibleAudioException.class)
                .hasMessageContaining("no speech");
    }

    @Test
    void should_fail_when_assistantHasNoAnswer() {
        var useCase = new ProcessVoiceCommandUseCase(
                audio -> "ruído",
                userMessage -> null,
                text -> new byte[0]);

        assertThatThrownBy(() -> useCase.execute(AUDIO))
                .isInstanceOf(UnintelligibleAudioException.class)
                .hasMessageContaining("ruído");
    }

    @Test
    void should_notCallTheModel_when_audioFormatIsUnsupported() {
        assertThatThrownBy(() -> new AudioInput("notes.txt", "x".getBytes(StandardCharsets.UTF_8)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("unsupported audio format 'txt'");
    }

    @Test
    void should_rejectEmptyAudio() {
        assertThatThrownBy(() -> new AudioInput("recording.m4a", new byte[0]))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("audio content is required");
    }

    @Test
    void should_acceptEverySupportedExtension() {
        List.of("recording.m4a", "recording.MP3", "recording.wav", "recording.webm")
                .forEach(name -> assertThat(new AudioInput(name, new byte[] {1}).filename()).isEqualTo(name));
    }
}
