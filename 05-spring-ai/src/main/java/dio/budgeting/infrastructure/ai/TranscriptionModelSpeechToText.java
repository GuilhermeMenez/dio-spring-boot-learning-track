package dio.budgeting.infrastructure.ai;

import dio.budgeting.application.input.AudioInput;
import dio.budgeting.application.port.SpeechToTextPort;
import org.springframework.ai.audio.transcription.TranscriptionModel;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.stereotype.Component;

@Component
public class TranscriptionModelSpeechToText implements SpeechToTextPort {
    private final TranscriptionModel transcriptionModel;

    public TranscriptionModelSpeechToText(TranscriptionModel transcriptionModel) {
        this.transcriptionModel = transcriptionModel;
    }

    @Override
    public String transcribe(AudioInput audio) {
        return transcriptionModel.transcribe(asNamedResource(audio));
    }

    /**
     * The provider infers the audio format from the file name, so the resource must keep one.
     */
    private static ByteArrayResource asNamedResource(AudioInput audio) {
        return new ByteArrayResource(audio.content()) {
            @Override
            public String getFilename() {
                return audio.filename();
            }
        };
    }
}
