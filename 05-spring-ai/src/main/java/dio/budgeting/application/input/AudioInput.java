package dio.budgeting.application.input;

import java.util.Locale;
import java.util.Set;

/**
 * Provider-neutral audio upload. Infrastructure adapts {@code MultipartFile} into this, so the
 * application layer stays free of servlet and Spring AI types.
 */
public record AudioInput(String filename, byte[] content) {
    private static final Set<String> SUPPORTED_EXTENSIONS =
            Set.of("flac", "m4a", "mp3", "mp4", "mpeg", "mpga", "oga", "ogg", "wav", "webm");

    public AudioInput {
        if (filename == null || filename.isBlank()) {
            throw new IllegalArgumentException("audio filename is required");
        }
        if (content == null || content.length == 0) {
            throw new IllegalArgumentException("audio content is required");
        }

        var extension = extensionOf(filename);
        if (!SUPPORTED_EXTENSIONS.contains(extension)) {
            throw new IllegalArgumentException(
                    "unsupported audio format '%s', supported formats: %s"
                            .formatted(extension, String.join(", ", SUPPORTED_EXTENSIONS.stream().sorted().toList())));
        }
    }

    private static String extensionOf(String filename) {
        var separator = filename.lastIndexOf('.');
        return separator < 0 ? "" : filename.substring(separator + 1).toLowerCase(Locale.ROOT);
    }
}
