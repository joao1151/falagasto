package br.com.falagasto.expense;

import br.com.falagasto.expense.ExpenseRepository.CategoryTotal;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

@Service
class ExpenseService {

    record Saved(Expense expense, boolean created) {}

    record Summary(YearMonth month, BigDecimal total, BigDecimal previousTotal, List<CategoryTotal> categories) {}

    private final ExpenseRepository expenses;
    private final Clock clock;

    ExpenseService(ExpenseRepository expenses, Clock clock) {
        this.expenses = expenses;
        this.clock = clock;
    }

    /**
     * Idempotent: the client chooses the id, so a double tap or a retry after a lost response
     * returns the expense already saved instead of charging it twice.
     */
    Saved create(UUID walletId, ExpenseRequest request) {
        Expense expense = new Expense(request.id(), walletId, clock.instant());
        request.applyTo(expense);
        try {
            return new Saved(expenses.saveAndFlush(expense), true);
        } catch (DataIntegrityViolationException e) {
            return expenses.findByIdAndWalletId(request.id(), walletId)
                    .map(existing -> new Saved(existing, false))
                    .orElseThrow(ExpenseConflictException::new);
        }
    }

    Expense update(UUID walletId, UUID id, ExpenseRequest request) {
        Expense expense = find(walletId, id);
        request.applyTo(expense);
        return expenses.save(expense);
    }

    void delete(UUID walletId, UUID id) {
        expenses.delete(find(walletId, id));
    }

    List<Expense> list(UUID walletId, YearMonth month) {
        return expenses.findByWalletIdAndSpentOnBetweenOrderBySpentOnDescCreatedAtDesc(
                walletId, month.atDay(1), month.atEndOfMonth());
    }

    Summary summary(UUID walletId, YearMonth month) {
        List<CategoryTotal> categories = totals(walletId, month);
        return new Summary(month, sum(categories), sum(totals(walletId, month.minusMonths(1))), categories);
    }

    YearMonth currentMonth() {
        return YearMonth.now(clock);
    }

    private Expense find(UUID walletId, UUID id) {
        return expenses.findByIdAndWalletId(id, walletId).orElseThrow(ExpenseNotFoundException::new);
    }

    private List<CategoryTotal> totals(UUID walletId, YearMonth month) {
        return expenses.totalsByCategory(walletId, month.atDay(1), month.atEndOfMonth());
    }

    private static BigDecimal sum(List<CategoryTotal> totals) {
        return totals.stream().map(CategoryTotal::total).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
