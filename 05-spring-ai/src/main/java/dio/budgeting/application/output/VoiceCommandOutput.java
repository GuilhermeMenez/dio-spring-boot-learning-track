package dio.budgeting.application.output;

/**
 * Result of a processed voice command.
 *
 * @param transcript what the user said, as transcribed
 * @param answer     the final answer produced after the assistant executed application tools
 */
public record VoiceCommandOutput(String transcript, String answer) {
}
