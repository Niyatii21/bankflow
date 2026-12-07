package com.bankflow.bankflow.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** One immutable record per operation; a transfer is visible to both accounts. */
@Entity
@Table(name = "bank_transactions")
public class BankTransaction {
    public enum Type { DEPOSIT, WITHDRAWAL, TRANSFER }
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, length = 36, updatable = false)
    private String referenceId;
    @Enumerated(EnumType.STRING) @Column(name = "transaction_type", nullable = false, length = 20, updatable = false)
    private Type type;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "source_account_id", updatable = false)
    private Account source;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "target_account_id", updatable = false)
    private Account target;
    @Column(nullable = false, precision = 19, scale = 2, updatable = false)
    private BigDecimal amount;
    @Column(precision = 19, scale = 2, updatable = false)
    private BigDecimal sourceBalanceAfter;
    @Column(precision = 19, scale = 2, updatable = false)
    private BigDecimal targetBalanceAfter;
    @Column(length = 255, updatable = false)
    private String description;
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected BankTransaction() {}
    public BankTransaction(Type type, Account source, Account target, BigDecimal amount, String description) {
        referenceId = UUID.randomUUID().toString();
        this.type = type;
        this.source = source;
        this.target = target;
        this.amount = amount;
        this.description = description;
        sourceBalanceAfter = source == null ? null : source.getBalance();
        targetBalanceAfter = target == null ? null : target.getBalance();
        createdAt = Instant.now();
    }
    public Long getId() { return id; }
    public String getReferenceId() { return referenceId; }
    public Type getType() { return type; }
    public Account getSource() { return source; }
    public Account getTarget() { return target; }
    public BigDecimal getAmount() { return amount; }
    public BigDecimal getSourceBalanceAfter() { return sourceBalanceAfter; }
    public BigDecimal getTargetBalanceAfter() { return targetBalanceAfter; }
    public String getDescription() { return description; }
    public Instant getCreatedAt() { return createdAt; }
}
