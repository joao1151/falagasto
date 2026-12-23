package br.com.falagasto.expense;

import br.com.falagasto.domain.Category;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/** Every query takes the wallet, so one visitor can never reach another visitor's rows. */
interface ExpenseRepository extends JpaRepository<Expense, UUID> {

    record CategoryTotal(Category category, BigDecimal total) {}

    Optional<Expense> findByIdAndWalletId(UUID id, UUID walletId);

    List<Expense> findByWalletIdAndSpentOnBetweenOrderBySpentOnDescCreatedAtDesc(UUID walletId, LocalDate from, LocalDate to);

    @Query("""
            select new br.com.falagasto.expense.ExpenseRepository$CategoryTotal(e.category, sum(e.amount))
            from Expense e
            where e.walletId = :walletId and e.spentOn between :from and :to
            group by e.category
            order by sum(e.amount) desc
            """)
    List<CategoryTotal> totalsByCategory(UUID walletId, LocalDate from, LocalDate to);
}
