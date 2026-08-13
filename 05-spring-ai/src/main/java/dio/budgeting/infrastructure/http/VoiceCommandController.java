package dio.budgeting.infrastructure.http;

import dio.budgeting.application.ProcessVoiceCommandUseCase;
import dio.budgeting.application.input.AudioInput;
import dio.budgeting.infrastructure.http.response.VoiceCommandResponse;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Entry point for voice commands. The controller only adapts HTTP to the use case: no
 * transcription, prompting or tool wiring happens here.
 */
@RestController
@RequestMapping("/transactions/voice")
public class VoiceCommandController {
    private final ProcessVoiceCommandUseCase processVoiceCommandUseCase;

    public VoiceCommandController(ProcessVoiceCommandUseCase processVoiceCommandUseCase) {
        this.processVoiceCommandUseCase = processVoiceCommandUseCase;
    }

    /** Returns the transcript and the assistant's final answer as JSON. */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public VoiceCommandResponse handle(@RequestParam("file") MultipartFile file) {
        var output = processVoiceCommandUseCase.execute(toAudioInput(file));
        return VoiceCommandResponse.from(output);
    }

    /**
     * Same flow, but the answer comes back as speech. The transcript and the answer travel in
     * headers so a client playing the audio can still show the text.
     */
    @PostMapping(path = "/speech", consumes = MediaType.MULTIPART_FORM_DATA_VALUE, produces = "audio/mpeg")
    public ResponseEntity<Resource> handleAsSpeech(@RequestParam("file") MultipartFile file) {
        var output = processVoiceCommandUseCase.executeAndSpeak(toAudioInput(file));
        var body = new ByteArrayResource(output.speech());

        return ResponseEntity.ok()
                .contentType(MediaType.valueOf("audio/mpeg"))
                .contentLength(body.contentLength())
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename("answer.mp3").build().toString())
                .header("X-Transcript", encodeHeader(output.transcript()))
                .header("X-Answer", encodeHeader(output.answer()))
                .body(body);
    }

    private static AudioInput toAudioInput(MultipartFile file) {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("an audio file must be uploaded under the 'file' part");
        }

        try {
            return new AudioInput(file.getOriginalFilename(), file.getBytes());
        } catch (IOException exception) {
            throw new UncheckedIOException("could not read the uploaded audio file", exception);
        }
    }

    /**
     * Header values are limited to ISO-8859-1, which would mangle Portuguese accents. Percent
     * encoding keeps them ASCII-safe; a client decodes them with {@code decodeURIComponent}.
     */
    private static String encodeHeader(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }
}
