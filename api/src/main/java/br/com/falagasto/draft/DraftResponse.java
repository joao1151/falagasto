package br.com.falagasto.draft;

import br.com.falagasto.domain.AmountParser.Mention;
import br.com.falagasto.domain.ExpenseDraft;
import br.com.falagasto.domain.Extraction;
import java.util.List;

/** @param highlights where the prices are in the transcript, so the person can check them at a glance */
public record DraftResponse(
        String transcript, Extraction.Engine engine, List<Highlight> highlights, List<ExpenseDraft> drafts) {

    public record Highlight(int start, int end) {
        static Highlight of(Mention mention) {
            return new Highlight(mention.start(), mention.end());
        }
    }
}
