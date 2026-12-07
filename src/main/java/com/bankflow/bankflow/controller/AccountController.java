package com.bankflow.bankflow.controller;

import com.bankflow.bankflow.dto.BankingDtos.*;
import com.bankflow.bankflow.service.BankingService;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class AccountController {
    private final BankingService banking;
    public AccountController(BankingService banking) { this.banking = banking; }

    @PostMapping("/accounts")
    public ResponseEntity<AccountResponse> open(@Valid @RequestBody OpenAccount request) {
        AccountResponse account = banking.open(request);
        return ResponseEntity.created(URI.create("/api/accounts/" + account.id())).body(account);
    }
    @GetMapping("/accounts/{id}")
    public AccountResponse get(@PathVariable Long id) { return banking.get(id); }
    @GetMapping("/accounts/{id}/balance")
    public Balance balance(@PathVariable Long id) {
        AccountResponse account = banking.get(id);
        return new Balance(id, account.balance(), account.currency());
    }
    public record Balance(Long accountId, java.math.BigDecimal balance, String currency) {}
    @GetMapping("/customers/{id}/accounts")
    public PageResponse<AccountResponse> customerAccounts(@PathVariable Long id,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return banking.customerAccounts(id, page, size);
    }
    @PostMapping("/accounts/{id}/close")
    public AccountResponse close(@PathVariable Long id) { return banking.close(id); }
    @PostMapping("/accounts/{id}/deposits")
    public ResponseEntity<TransactionResponse> deposit(@PathVariable Long id, @Valid @RequestBody MoneyRequest request) {
        return ResponseEntity.status(201).body(banking.deposit(id, request));
    }
    @PostMapping("/accounts/{id}/withdrawals")
    public ResponseEntity<TransactionResponse> withdraw(@PathVariable Long id, @Valid @RequestBody MoneyRequest request) {
        return ResponseEntity.status(201).body(banking.withdraw(id, request));
    }
    @PostMapping("/transfers")
    public ResponseEntity<TransactionResponse> transfer(@Valid @RequestBody TransferRequest request) {
        return ResponseEntity.status(201).body(banking.transfer(request));
    }
    @GetMapping("/accounts/{id}/transactions")
    public PageResponse<TransactionResponse> history(@PathVariable Long id,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return banking.history(id, page, size);
    }
}
