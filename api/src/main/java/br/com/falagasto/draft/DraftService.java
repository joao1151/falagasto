package br.com.falagasto.draft;

import br.com.falagasto.domain.AmountParser;
import br.com.falagasto.domain.DraftFactory;
import br.com.falagasto.domain.Extraction;
import br.com.falagasto.domain.RuleBasedExtractor;
import br.com.falagasto.draft.DraftResponse.Highlight;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/** Sentence in, checked drafts out. Nothing is saved here. */
@Service
public class DraftService {

    private static final Logger log = LoggerFactory.getLogger(DraftService.class);

    private final Optional<AiExtractor> ai;
    private final RuleBasedExtractor rules;
    private final DraftFactory drafts;
    private final AmountParser amounts;
    private final Clock clock;

    DraftService(
            Optional<AiExtractor> ai,
            RuleBasedExtractor rules,
            DraftFactory drafts,
            AmountParser amounts,
            Clock clock) {
        this.ai = ai;
        this.rules = rules;
        this.drafts = drafts;
        this.amounts = amounts;
        this.clock = clock;
    }

    public boolean understandsAudio() {
        return ai.isPresent();
    }

    /** Text still works when the model is missing or down: the rules take over. */
    public DraftResponse fromText(String text) {
        LocalDate today = LocalDate.now(clock);
        if (ai.isPresent()) {
            try {
                return respond(ai.get().fromText(text, today), today);
            } catch (RuntimeException e) {
                log.warn("Model failed on text, using rules instead: {}", e.toString());
            }
        }
        return respond(rules.extract(text, today), today);
    }

    public DraftResponse fromAudio(AudioClip clip) {
        LocalDate today = LocalDate.now(clock);
        AiExtractor extractor = ai.orElseThrow(() -> new AiUnavailableException(
                "O lançamento por voz não está ligado neste servidor. Escreva o gasto.", null));
        try {
            return respond(extractor.fromAudio(clip, today), today);
        } catch (RuntimeException e) {
            log.warn("Model failed on audio: {}", e.toString());
            throw new AiUnavailableException("Não consegui ouvir agora. Tente de novo ou escreva o gasto.", e);
        }
    }

    private DraftResponse respond(Extraction extraction, LocalDate today) {
        List<Highlight> highlights =
                amounts.prices(extraction.transcript()).stream().map(Highlight::of).toList();
        return new DraftResponse(
                extraction.transcript(), extraction.engine(), highlights, drafts.create(extraction, today));
    }
}
