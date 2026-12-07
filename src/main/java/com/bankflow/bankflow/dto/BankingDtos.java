package com.bankflow.bankflow.dto;

import com.bankflow.bankflow.entity.Account;
import com.bankflow.bankflow.entity.BankTransaction;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.springframework.data.domain.Page;

/** API contracts keep persistence fields out of client-controlled input. */
public final class BankingDtos {
    private BankingDtos() {}

    public record OpenAccount(@NotNull @Positive Long customerId,
                              @NotNull Account.Type accountType) {}
    public record MoneyRequest(
            @NotNull @DecimalMin("0.01") @Digits(integer = 17, fraction = 2) BigDecimal amount,
            @Size(max = 255) String description) {}
    public record TransferRequest(@NotNull @Positive Long sourceAccountId,
            @NotNull @Positive Long targetAccountId,
            @NotNull @DecimalMin("0.01") @Digits(integer = 17, fraction = 2) BigDecimal amount,
            @Size(max = 255) String description) {}

    public record AccountResponse(Long id, String accountNumber, Long customerId,
            Account.Type accountType, BigDecimal balance, String currency,
            Account.Status status, Instant createdAt) {
        public static AccountResponse from(Account a) {
            return new AccountResponse(a.getId(), a.getAccountNumber(), a.getCustomer().getId(),
                    a.getAccountType(), a.getBalance(), a.getCurrency(), a.getStatus(), a.getCreatedAt());
        }
    }
    public record TransactionResponse(Long id, String referenceId, BankTransaction.Type type,
            Long sourceAccountId, Long targetAccountId, BigDecimal amount,
            BigDecimal sourceBalanceAfter, BigDecimal targetBalanceAfter,
            String description, Instant createdAt) {
        public static TransactionResponse from(BankTransaction t) {
            return new TransactionResponse(t.getId(), t.getReferenceId(), t.getType(),
                    t.getSource() == null ? null : t.getSource().getId(),
                    t.getTarget() == null ? null : t.getTarget().getId(), t.getAmount(),
                    t.getSourceBalanceAfter(), t.getTargetBalanceAfter(), t.getDescription(), t.getCreatedAt());
        }
    }
    public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {
        public static <T> PageResponse<T> from(Page<T> page) {
            return new PageResponse<>(page.getContent(), page.getNumber(), page.getSize(),
                    page.getTotalElements(), page.getTotalPages());
        }
    }
}
