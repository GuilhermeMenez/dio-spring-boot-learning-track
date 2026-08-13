package dio.budgeting.application;

import dio.budgeting.application.exception.UnintelligibleAudioException;
import dio.budgeting.application.input.AudioInput;
import dio.budgeting.application.output.SpokenVoiceCommandOutput;
import dio.budgeting.application.output.VoiceCommandOutput;
import dio.budgeting.application.port.BudgetingAssistantPort;
import dio.budgeting.application.port.SpeechToTextPort;
import dio.budgeting.application.port.TextToSpeechPort;
import org.springframework.stereotype.Service;

/**
 * Orchestrates the voice command flow:
 *
 * <ol>
 *     <li>receive the uploaded audio;</li>
 *     <li>transcribe it into text;</li>
 *     <li>let the model interpret the intent;</li>
 *     <li>the model calls a real application use case;</li>
 *     <li>transactions are created or queried;</li>
 *     <li>a final answer is produced (optionally as speech).</li>
 * </ol>
 *
 * Steps 3 to 5 happen behind {@link BudgetingAssistantPort}: the tools registered on the chat
 * client are the very same use cases the REST API calls, so voice and HTTP share one behaviour.
 */
@Service
public class ProcessVoiceCommandUseCase {
    private final SpeechToTextPort speechToText;
    private final BudgetingAssistantPort assistant;
    private final TextToSpeechPort textToSpeech;

    public ProcessVoiceCommandUseCase(SpeechToTextPort speechToText,
                                      BudgetingAssistantPort assistant,
                                      TextToSpeechPort textToSpeech) {
        this.speechToText = speechToText;
        this.assistant = assistant;
        this.textToSpeech = textToSpeech;
    }

    public VoiceCommandOutput execute(AudioInput audio) {
        var transcript = speechToText.transcribe(audio);
        if (transcript == null || transcript.isBlank()) {
            throw new UnintelligibleAudioException("no speech could be transcribed from the audio");
        }

        var answer = assistant.reply(transcript.strip());
        if (answer == null || answer.isBlank()) {
            throw new UnintelligibleAudioException(
                    "the transcribed command could not be understood: " + transcript.strip());
        }

        return new VoiceCommandOutput(transcript.strip(), answer.strip());
    }

    public SpokenVoiceCommandOutput executeAndSpeak(AudioInput audio) {
        var output = execute(audio);
        return new SpokenVoiceCommandOutput(
                output.transcript(), output.answer(), textToSpeech.synthesize(output.answer()));
    }
}
