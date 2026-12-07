package com.bankflow.bankflow.service;

import com.bankflow.bankflow.dto.BankingDtos.*;
import com.bankflow.bankflow.entity.*;
import com.bankflow.bankflow.repository.*;
import com.bankflow.bankflow.security.CurrentCustomer;
import java.math.BigDecimal;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class BankingService {
    private static final BigDecimal MAX_BALANCE = new BigDecimal("99999999999999999.99");
    private final AccountRepository accounts;
    private final CustomerRepository customers;
    private final BankTransactionRepository transactions;
    private final CurrentCustomer currentCustomer;

    public BankingService(AccountRepository accounts, CustomerRepository customers,
                          BankTransactionRepository transactions, CurrentCustomer currentCustomer) {
        this.accounts = accounts;
        this.customers = customers;
        this.transactions = transactions;
        this.currentCustomer = currentCustomer;
    }

    @Transactional
    public AccountResponse open(OpenAccount request) {
        Customer customer = customers.findById(request.customerId())
                .orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Customer not found"));
        currentCustomer.requireOwner(customer);
        return AccountResponse.from(accounts.save(new Account(customer, request.accountType())));
    }

    public AccountResponse get(Long id) {
        Account account = find(id);
        currentCustomer.requireOwner(account.getCustomer());
        return AccountResponse.from(account);
    }

    public PageResponse<AccountResponse> customerAccounts(Long customerId, int page, int size) {
        Customer customer = customers.findById(customerId)
                .orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Customer not found"));
        currentCustomer.requireOwner(customer);
        return PageResponse.from(accounts.findByCustomerId(customerId, pagination(page, size, "id"))
                .map(AccountResponse::from));
    }

    public PageResponse<TransactionResponse> history(Long id, int page, int size) {
        Account account = find(id);
        currentCustomer.requireOwner(account.getCustomer());
        return PageResponse.from(transactions.history(id, pagination(page, size, "createdAt", "id"))
                .map(TransactionResponse::from));
    }

    @Transactional
    public AccountResponse close(Long id) {
        Account account = locked(id);
        currentCustomer.requireOwner(account.getCustomer());
        active(account);
        if (account.getBalance().signum() != 0) throw error(HttpStatus.CONFLICT, "Withdraw or transfer the balance before closing");
        account.close();
        return AccountResponse.from(account);
    }

    @Transactional
    public TransactionResponse deposit(Long id, MoneyRequest request) {
        validateAmount(request.amount());
        Account account = locked(id);
        currentCustomer.requireOwner(account.getCustomer());
        active(account);
        capacity(account, request.amount());
        account.credit(request.amount());
        return record(BankTransaction.Type.DEPOSIT, null, account, request.amount(), request.description());
    }

    @Transactional
    public TransactionResponse withdraw(Long id, MoneyRequest request) {
        validateAmount(request.amount());
        Account account = locked(id);
        currentCustomer.requireOwner(account.getCustomer());
        active(account);
        sufficient(account, request.amount());
        account.debit(request.amount());
        return record(BankTransaction.Type.WITHDRAWAL, account, null, request.amount(), request.description());
    }

    @Transactional
    public TransactionResponse transfer(TransferRequest request) {
        validateAmount(request.amount());
        if (request.sourceAccountId().equals(request.targetAccountId())) {
            throw error(HttpStatus.BAD_REQUEST, "Source and target accounts must differ");
        }
        // Every transfer takes locks in ascending ID order to avoid opposite-direction deadlocks.
        long low = Math.min(request.sourceAccountId(), request.targetAccountId());
        long high = Math.max(request.sourceAccountId(), request.targetAccountId());
        Account first = locked(low);
        Account second = locked(high);
        Account source = first.getId().equals(request.sourceAccountId()) ? first : second;
        Account target = source == first ? second : first;
        currentCustomer.requireOwner(source.getCustomer());
        active(source);
        active(target);
        sufficient(source, request.amount());
        capacity(target, request.amount());
        source.debit(request.amount());
        target.credit(request.amount());
        return record(BankTransaction.Type.TRANSFER, source, target, request.amount(), request.description());
    }

    private TransactionResponse record(BankTransaction.Type type, Account source, Account target,
                                       BigDecimal amount, String description) {
        return TransactionResponse.from(transactions.save(new BankTransaction(type, source, target, amount, description)));
    }
    private Account find(Long id) {
        return accounts.findById(id).orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Account not found"));
    }
    private Account locked(Long id) {
        return accounts.findLockedById(id).orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Account not found"));
    }
    private void active(Account a) {
        if (a.getStatus() != Account.Status.ACTIVE) throw error(HttpStatus.CONFLICT, "Account is closed");
    }
    private void sufficient(Account a, BigDecimal amount) {
        if (a.getBalance().compareTo(amount) < 0) throw error(HttpStatus.CONFLICT, "Insufficient funds");
    }
    private void capacity(Account a, BigDecimal amount) {
        if (a.getBalance().add(amount).compareTo(MAX_BALANCE) > 0) {
            throw error(HttpStatus.CONFLICT, "Account balance limit exceeded");
        }
    }
    private void validateAmount(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0 || amount.scale() > 2 || amount.compareTo(MAX_BALANCE) > 0) {
            throw error(HttpStatus.BAD_REQUEST, "Amount must be positive with at most two decimal places");
        }
    }
    private Pageable pagination(int page, int size, String... sort) {
        if (page < 0 || size < 1 || size > 100) throw error(HttpStatus.BAD_REQUEST, "Page must be >= 0 and size between 1 and 100");
        return PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, sort));
    }
    private ResponseStatusException error(HttpStatus status, String message) {
        return new ResponseStatusException(status, message);
    }
}
