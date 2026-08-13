package dio.budgeting.infrastructure.http;

import dio.budgeting.application.ProcessVoiceCommandUseCase;
import dio.budgeting.application.exception.UnintelligibleAudioException;
import dio.budgeting.application.output.SpokenVoiceCommandOutput;
import dio.budgeting.application.output.VoiceCommandOutput;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Web slice only: the use case is mocked, so no database, OpenAI key or audio provider is needed.
 */
@WebMvcTest(VoiceCommandController.class)
class VoiceCommandControllerTest {
    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    ProcessVoiceCommandUseCase processVoiceCommandUseCase;

    private static MockMultipartFile audio(String filename) {
        return new MockMultipartFile("file", filename, "audio/m4a", "fake-audio".getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void should_returnTranscriptAndAnswer_when_audioIsUploaded() throws Exception {
        given(processVoiceCommandUseCase.execute(any()))
                .willReturn(new VoiceCommandOutput("Gastei 80 reais no mercado",
                        "Registrei 80 reais em GROCERIES: mercado."));

        mockMvc.perform(multipart("/transactions/voice").file(audio("recording-1.m4a")))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.transcript").value("Gastei 80 reais no mercado"))
                .andExpect(jsonPath("$.answer").value("Registrei 80 reais em GROCERIES: mercado."));
    }

    @Test
    void should_returnMp3WithTextHeaders_when_speechIsRequested() throws Exception {
        given(processVoiceCommandUseCase.executeAndSpeak(any()))
                .willReturn(new SpokenVoiceCommandOutput("Quanto gastei?", "Você gastou 80 reais.",
                        "fake-mp3".getBytes(StandardCharsets.UTF_8)));

        mockMvc.perform(multipart("/transactions/voice/speech").file(audio("recording-1.m4a")))
                .andExpect(status().isOk())
                .andExpect(content().contentType("audio/mpeg"))
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"answer.mp3\""))
                .andExpect(header().string("X-Transcript", "Quanto%20gastei%3F"))
                .andExpect(header().string("X-Answer", "Voc%C3%AA%20gastou%2080%20reais."))
                .andExpect(content().bytes("fake-mp3".getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void should_returnBadRequest_when_uploadedFileIsEmpty() throws Exception {
        var empty = new MockMultipartFile("file", "recording-1.m4a", "audio/m4a", new byte[0]);

        mockMvc.perform(multipart("/transactions/voice").file(empty))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("an audio file must be uploaded under the 'file' part"));
    }

    @Test
    void should_returnBadRequest_when_audioFormatIsUnsupported() throws Exception {
        mockMvc.perform(multipart("/transactions/voice").file(audio("notes.txt")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("unsupported audio format")));
    }

    @Test
    void should_returnUnprocessableEntity_when_audioCarriesNoCommand() throws Exception {
        willThrow(new UnintelligibleAudioException("no speech could be transcribed from the audio"))
                .given(processVoiceCommandUseCase).execute(any());

        mockMvc.perform(multipart("/transactions/voice").file(audio("recording-1.m4a")))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.title").value("Audio could not be interpreted"));
    }
}
