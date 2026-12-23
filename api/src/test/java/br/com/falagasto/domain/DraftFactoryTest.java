package br.com.falagasto.domain;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.falagasto.domain.Extraction.Engine;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Each test is a way a language model can be wrong. */
class DraftFactoryTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 22);

    private final DraftFactory factory = new DraftFactory(new AmountParser());

    @Test
    void acceptsAnAnswerThatMatchesTheTranscript() {
        ExpenseDraft draft = draft("ontem gastei quarenta no mercado", "40", "mercado", "groceries", "2026-12-21");

        assertThat(draft).isEqualTo(new ExpenseDraft(
                new BigDecimal("40.00"), "Mercado", Category.GROCERIES, LocalDate.of(2026, 12, 21), List.of()));
    }

    @Test
    void flagsAnAmountNobodySaid() {
        assertThat(draft("gastei quarenta no mercado", "400", "mercado", "GROCERIES", "2026-12-22").issues())
                .containsExactly(DraftIssue.AMOUNT_NOT_IN_TRANSCRIPT);
    }

    @Test
    void refusesMissingZeroNegativeAndAbsurdAmounts() {
        for (String amount : new String[] {null, "0", "-10", "0.001", "99999999999"}) {
            ExpenseDraft draft = draft("comprei pão", amount, "pão", "GROCERIES", "2026-12-22");
            assertThat(draft.amount()).as("amount %s", amount).isNull();
            assertThat(draft.issues()).containsExactly(DraftIssue.AMOUNT_MISSING);
        }
    }

    @Test
    void replacesAFutureOrUnreadableDate() {
        for (String date : new String[] {null, "ontem", "2027-01-01", "1999-01-01"}) {
            ExpenseDraft draft = draft("40 no mercado", "40", "mercado", "GROCERIES", date);
            assertThat(draft.spentOn()).as("date %s", date).isEqualTo(TODAY);
            assertThat(draft.issues()).containsExactly(DraftIssue.DATE_REPLACED_BY_TODAY);
        }
    }

    @Test
    void replacesAnInventedCategory() {
        ExpenseDraft draft = draft("40 no pet shop", "40", "pet shop", "PETS", "2026-12-22");

        assertThat(draft.category()).isEqualTo(Category.OTHER);
        assertThat(draft.issues()).containsExactly(DraftIssue.CATEGORY_UNKNOWN);
    }

    @Test
    void warnsAboutLargeAmounts() {
        assertThat(draft("oito mil reais de aluguel", "8000", "aluguel", "HOUSING", "2026-12-22").issues())
                .containsExactly(DraftIssue.AMOUNT_UNUSUALLY_HIGH);
    }

    private ExpenseDraft draft(String transcript, String amount, String description, String category, String date) {
        var extracted = new ExtractedExpense(amount == null ? null : new BigDecimal(amount), description, category, date);
        return factory.create(new Extraction(transcript, List.of(extracted), Engine.AI), TODAY).getFirst();
    }
}
