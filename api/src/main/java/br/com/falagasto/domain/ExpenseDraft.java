package br.com.falagasto.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** A checked suggestion, waiting for the person to confirm or correct it. Never saved by itself. */
public record ExpenseDraft(
        BigDecimal amount,
        String description,
        Category category,
        LocalDate spentOn,
        List<DraftIssue> issues) {}
