package br.com.falagasto.domain;

import java.util.List;

/** What an extractor understood from a sentence: the words, and the expenses found in them. */
public record Extraction(String transcript, List<ExtractedExpense> expenses, Engine engine) {

    public enum Engine { AI, RULES }

    public Extraction {
        transcript = PortugueseText.compose(transcript);
        expenses = expenses == null ? List.of() : List.copyOf(expenses);
    }
}
