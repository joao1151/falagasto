package br.com.falagasto.draft;

import br.com.falagasto.domain.Extraction;
import java.time.LocalDate;

/** Port to a language model. Implementations may throw any runtime exception when the provider fails. */
public interface AiExtractor {

    Extraction fromText(String text, LocalDate today);

    Extraction fromAudio(AudioClip clip, LocalDate today);
}
