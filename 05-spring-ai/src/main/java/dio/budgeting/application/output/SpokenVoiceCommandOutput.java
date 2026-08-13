package dio.budgeting.application.output;

/**
 * A processed voice command whose answer was also rendered as speech.
 *
 * @param speech MP3 bytes of {@code answer}
 */
public record SpokenVoiceCommandOutput(String transcript, String answer, byte[] speech) {
}
