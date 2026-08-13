package dio.budgeting.application.port;

/**
 * Optional tail of the voice flow: read the final answer back to the user as audio.
 */
public interface TextToSpeechPort {
    byte[] synthesize(String text);
}
