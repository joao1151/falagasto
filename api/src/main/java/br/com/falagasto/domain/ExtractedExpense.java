package br.com.falagasto.domain;

import java.math.BigDecimal;

/**
 * One expense exactly as an extractor returned it. Every field is untrusted and may be null:
 * {@link DraftFactory} is what turns it into something safe to show.
 */
public record ExtractedExpense(BigDecimal amount, String description, String category, String date) {}
