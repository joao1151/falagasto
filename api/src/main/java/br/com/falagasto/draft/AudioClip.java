package br.com.falagasto.draft;

import java.util.Map;

/** A short recording, with the media type already reduced to one the model accepts. */
public record AudioClip(byte[] bytes, String mediaType) {

    /** What browsers produce (Chrome and Firefox: WebM; Safari: MP4) and what people may upload. */
    private static final Map<String, String> ACCEPTED = Map.of(
            "audio/webm", "audio/webm",
            "video/webm", "audio/webm",
            "audio/ogg", "audio/ogg",
            "audio/mp4", "audio/m4a",
            "audio/x-m4a", "audio/m4a",
            "audio/m4a", "audio/m4a",
            "audio/mpeg", "audio/mpeg",
            "audio/wav", "audio/wav",
            "audio/x-wav", "audio/wav");

    public static AudioClip of(byte[] bytes, String contentType) {
        // "audio/webm;codecs=opus" -> "audio/webm"
        String type = contentType == null ? "" : contentType.split(";")[0].strip().toLowerCase();
        String accepted = ACCEPTED.get(type);
        if (accepted == null || bytes.length == 0) {
            throw new UnsupportedAudioException();
        }
        return new AudioClip(bytes, accepted);
    }
}
