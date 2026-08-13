package dio.budgeting.infrastructure.http.response;

import dio.budgeting.application.output.VoiceCommandOutput;

public record VoiceCommandResponse(String transcript, String answer) {
    public static VoiceCommandResponse from(VoiceCommandOutput output) {
        return new VoiceCommandResponse(output.transcript(), output.answer());
    }
}
