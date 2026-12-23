package br.com.falagasto.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class RuleBasedExtractorTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 22);

    private final RuleBasedExtractor extractor =
            new RuleBasedExtractor(new AmountParser(), new DateParser(), new CategoryMatcher());

    @Test
    void splitsASentenceWithSeveralExpenses() {
        assertThat(extract("Paguei doze e noventa no café, 30 reais de gasolina e 1.200 de aluguel"))
                .extracting(ExtractedExpense::amount, ExtractedExpense::description, ExtractedExpense::category)
                .containsExactly(
                        tuple(new BigDecimal("12.90"), "café", "RESTAURANTS"),
                        tuple(new BigDecimal("30.00"), "gasolina", "TRANSPORT"),
                        tuple(new BigDecimal("1200.00"), "aluguel", "HOUSING"));
    }

    @Test
    void appliesASharedDateToEveryExpense() {
        assertThat(extract("ontem gastei 40 no mercado e 25 no uber"))
                .extracting(ExtractedExpense::date)
                .containsExactly("2026-12-21", "2026-12-21");
    }

    @Test
    void keepsTheUsefulWordsOfTheDescription() {
        assertThat(extract("almoço com a Ana e o Pedro 86,50 anteontem"))
                .extracting(ExtractedExpense::description)
                .containsExactly("almoço com a Ana e o Pedro");
    }

    @Test
    void readsAccentsTypedAsSeparateCharacters() { // what macOS file names and some keyboards produce
        String decomposed = Normalizer.normalize("café, pão e açaí por 30 reais", Normalizer.Form.NFD);

        assertThat(extract(decomposed)).singleElement()
                .extracting(ExtractedExpense::description)
                .isEqualTo("café pão e açaí");
    }

    private List<ExtractedExpense> extract(String sentence) {
        return extractor.extract(sentence, TODAY).expenses();
    }
}
