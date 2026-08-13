package dio.budgeting.application.port;

import dio.budgeting.application.input.AudioInput;

/**
 * Step 2 of the voice flow: turn an uploaded audio file into text.
 *
 * <p>Declared by the application layer and implemented by infrastructure, so use cases never
 * depend on a concrete speech-to-text provider.
 */
public interface SpeechToTextPort {
    String transcribe(AudioInput audio);
}
