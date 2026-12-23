package br.com.falagasto.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * Turns untrusted extractor output into drafts. A language model can return an amount nobody said,
 * a date in the future or a category that does not exist; each of these becomes an issue the person
 * sees before confirming, instead of a wrong number in the books.
 */
public final class DraftFactory {

    static final BigDecimal MAX_AMOUNT = new BigDecimal("9999999.99");
    private static final BigDecimal UNUSUALLY_HIGH = new BigDecimal("5000");
    private static final int MAX_DESCRIPTION = 120;
    private static final int MAX_DRAFTS = 10;

    private final AmountParser amounts;

    public DraftFactory(AmountParser amounts) {
        this.amounts = amounts;
    }

    public List<ExpenseDraft> create(Extraction extraction, LocalDate today) {
        return extraction.expenses().stream()
                .limit(MAX_DRAFTS)
                .map(e -> draft(e, extraction.transcript(), today))
                .toList();
    }

    private ExpenseDraft draft(ExtractedExpense extracted, String transcript, LocalDate today) {
        List<DraftIssue> issues = new ArrayList<>();

        BigDecimal amount = usableAmount(extracted.amount());
        if (amount == null) {
            issues.add(DraftIssue.AMOUNT_MISSING);
        } else {
            if (!amounts.isMentioned(amount, transcript)) {
                issues.add(DraftIssue.AMOUNT_NOT_IN_TRANSCRIPT);
            }
            if (amount.compareTo(UNUSUALLY_HIGH) >= 0) {
                issues.add(DraftIssue.AMOUNT_UNUSUALLY_HIGH);
            }
        }

        LocalDate spentOn = parseDate(extracted.date());
        if (spentOn == null || spentOn.isAfter(today) || spentOn.isBefore(today.minusYears(5))) {
            spentOn = today;
            issues.add(DraftIssue.DATE_REPLACED_BY_TODAY);
        }

        Category category = Category.from(extracted.category()).orElse(null);
        if (category == null) {
            category = Category.OTHER;
            issues.add(DraftIssue.CATEGORY_UNKNOWN);
        }

        return new ExpenseDraft(amount, cleanDescription(extracted.description()), category, spentOn, List.copyOf(issues));
    }

    private static BigDecimal usableAmount(BigDecimal amount) {
        if (amount == null) {
            return null;
        }
        BigDecimal rounded = amount.setScale(2, RoundingMode.HALF_UP);
        return rounded.signum() > 0 && rounded.compareTo(MAX_AMOUNT) <= 0 ? rounded : null;
    }

    private static LocalDate parseDate(String date) {
        try {
            return date == null ? null : LocalDate.parse(date.strip());
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private static String cleanDescription(String description) {
        String text = description == null ? "" : description.replaceAll("\\s+", " ").strip();
        if (text.isEmpty()) {
            return "Gasto";
        }
        text = text.length() > MAX_DESCRIPTION ? text.substring(0, MAX_DESCRIPTION).strip() : text;
        return text.substring(0, 1).toUpperCase() + text.substring(1);
    }
}
