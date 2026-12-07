package com.bankflow.bankflow.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "accounts")
public class Account {
    public enum Type { SAVINGS, CURRENT }
    public enum Status { ACTIVE, CLOSED }
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, length = 36, updatable = false)
    private String accountNumber;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false, updatable = false)
    private Customer customer;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private Type accountType;
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal balance;
    @Column(nullable = false, length = 3)
    private String currency;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private Status status;
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected Account() {}
    public Account(Customer customer, Type type) {
        this.customer = customer;
        this.accountType = type;
        accountNumber = UUID.randomUUID().toString();
        balance = new BigDecimal("0.00");
        currency = "INR";
        status = Status.ACTIVE;
        createdAt = Instant.now();
    }
    public void credit(BigDecimal amount) { balance = balance.add(amount); }
    public void debit(BigDecimal amount) { balance = balance.subtract(amount); }
    public void close() { status = Status.CLOSED; }
    public Long getId() { return id; }
    public String getAccountNumber() { return accountNumber; }
    public Customer getCustomer() { return customer; }
    public Type getAccountType() { return accountType; }
    public BigDecimal getBalance() { return balance; }
    public String getCurrency() { return currency; }
    public Status getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
}
