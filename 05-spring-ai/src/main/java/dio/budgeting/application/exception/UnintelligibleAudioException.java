package dio.budgeting.application.exception;

/**
 * Raised when the audio is technically valid but carries no usable command.
 */
public class UnintelligibleAudioException extends RuntimeException {
    public UnintelligibleAudioException(String message) {
        super(message);
    }
}
