package br.com.falagasto.expense;

import br.com.falagasto.domain.Category;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

record ExpenseRequest(
        @NotNull(message = "Falta o identificador do gasto.")
        UUID id,
        @NotNull(message = "Informe o valor.")
        @DecimalMin(value = "0.01", message = "O valor precisa ser maior que zero.")
        @Digits(integer = 7, fraction = 2, message = "Use um valor com até duas casas decimais.")
        BigDecimal amount,
        @NotBlank(message = "Descreva o gasto.")
        @Size(max = 120, message = "Descreva em até 120 caracteres.")
        String description,
        @NotNull(message = "Escolha uma categoria.")
        Category category,
        @NotNull(message = "Informe a data.")
        LocalDate spentOn) {

    void applyTo(Expense expense) {
        expense.update(amount, description.strip(), category, spentOn);
    }
}
