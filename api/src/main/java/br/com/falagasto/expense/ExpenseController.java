package br.com.falagasto.expense;

import br.com.falagasto.domain.Category;
import br.com.falagasto.expense.ExpenseService.Saved;
import br.com.falagasto.expense.ExpenseService.Summary;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The wallet is a random UUID kept by the browser: a private notebook per visitor, without sign-up. */
@RestController
@RequestMapping("/api/expenses")
class ExpenseController {

    private static final String WALLET = "X-Wallet-Id";

    record ExpenseResponse(UUID id, BigDecimal amount, String description, Category category, LocalDate spentOn) {
        static ExpenseResponse of(Expense e) {
            return new ExpenseResponse(e.getId(), e.getAmount(), e.getDescription(), e.getCategory(), e.getSpentOn());
        }
    }

    private final ExpenseService expenses;

    ExpenseController(ExpenseService expenses) {
        this.expenses = expenses;
    }

    @GetMapping
    List<ExpenseResponse> list(@RequestHeader(WALLET) UUID walletId, @RequestParam(required = false) YearMonth month) {
        return expenses.list(walletId, orCurrent(month)).stream().map(ExpenseResponse::of).toList();
    }

    @GetMapping("/summary")
    Summary summary(@RequestHeader(WALLET) UUID walletId, @RequestParam(required = false) YearMonth month) {
        return expenses.summary(walletId, orCurrent(month));
    }

    /** 201 when saved, 200 when this id was already saved. */
    @PostMapping
    ResponseEntity<ExpenseResponse> create(
            @RequestHeader(WALLET) UUID walletId, @Valid @RequestBody ExpenseRequest request) {
        Saved saved = expenses.create(walletId, request);
        return ResponseEntity.status(saved.created() ? HttpStatus.CREATED : HttpStatus.OK)
                .body(ExpenseResponse.of(saved.expense()));
    }

    @PutMapping("/{id}")
    ExpenseResponse update(
            @RequestHeader(WALLET) UUID walletId, @PathVariable UUID id, @Valid @RequestBody ExpenseRequest request) {
        return ExpenseResponse.of(expenses.update(walletId, id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@RequestHeader(WALLET) UUID walletId, @PathVariable UUID id) {
        expenses.delete(walletId, id);
    }

    private YearMonth orCurrent(YearMonth month) {
        return month == null ? expenses.currentMonth() : month;
    }
}
