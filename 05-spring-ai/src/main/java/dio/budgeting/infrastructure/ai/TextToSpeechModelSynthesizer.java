package dio.budgeting.infrastructure.ai;

import dio.budgeting.application.port.TextToSpeechPort;
import org.springframework.ai.audio.tts.TextToSpeechModel;
import org.springframework.stereotype.Component;

@Component
public class TextToSpeechModelSynthesizer implements TextToSpeechPort {
    private final TextToSpeechModel textToSpeechModel;

    public TextToSpeechModelSynthesizer(TextToSpeechModel textToSpeechModel) {
        this.textToSpeechModel = textToSpeechModel;
    }

    @Override
    public byte[] synthesize(String text) {
        return textToSpeechModel.call(text);
    }
}
