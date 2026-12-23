package br.com.falagasto.expense;

import br.com.falagasto.domain.Category;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.data.domain.Persistable;

@Entity
@Table(name = "expenses")
public class Expense implements Persistable<UUID> {

    @Id
    private UUID id;

    private UUID walletId;
    private BigDecimal amount;
    private String description;

    @Enumerated(EnumType.STRING)
    private Category category;

    private LocalDate spentOn;
    private Instant createdAt;

    /** The id comes from the client, so JPA needs to be told whether the row exists. */
    @Transient
    private boolean isNew = true;

    protected Expense() {}

    Expense(UUID id, UUID walletId, Instant createdAt) {
        this.id = id;
        this.walletId = walletId;
        this.createdAt = createdAt;
    }

    void update(BigDecimal amount, String description, Category category, LocalDate spentOn) {
        this.amount = amount;
        this.description = description;
        this.category = category;
        this.spentOn = spentOn;
    }

    @PostLoad
    @PostPersist
    void markStored() {
        isNew = false;
    }

    @Override
    public UUID getId() {
        return id;
    }

    @Override
    public boolean isNew() {
        return isNew;
    }

    UUID getWalletId() {
        return walletId;
    }

    BigDecimal getAmount() {
        return amount;
    }

    String getDescription() {
        return description;
    }

    Category getCategory() {
        return category;
    }

    LocalDate getSpentOn() {
        return spentOn;
    }
}
