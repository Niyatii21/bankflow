package com.bankflow.bankflow;

import com.bankflow.bankflow.dto.BankingDtos.*;
import com.bankflow.bankflow.entity.*;
import com.bankflow.bankflow.repository.*;
import com.bankflow.bankflow.service.*;
import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.server.ResponseStatusException;
import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class BankingIntegrationTests {
    @Autowired BankingService banking;
    @Autowired CustomerService customers;
    @Autowired BankTransactionRepository transactions;

    private Long account() {
        Customer c = customers.createCustomer(new Customer("Demo Customer", UUID.randomUUID() + "@example.com", null));
        return banking.open(new OpenAccount(c.getId(), Account.Type.SAVINGS)).id();
    }
    private MoneyRequest money(String amount) { return new MoneyRequest(new BigDecimal(amount), "Integration test"); }
    private TransferRequest transfer(Long from, Long to, String amount) {
        return new TransferRequest(from, to, new BigDecimal(amount), "Transfer");
    }

    @Test void depositWithdrawAndTransferProduceConsistentHistory() {
        Long source = account(), target = account();
        banking.deposit(source, money("1000.00"));
        banking.withdraw(source, money("100.25"));
        TransactionResponse result = banking.transfer(transfer(source, target, "249.75"));
        assertThat(banking.get(source).balance()).isEqualByComparingTo("650.00");
        assertThat(banking.get(target).balance()).isEqualByComparingTo("249.75");
        assertThat(result.sourceBalanceAfter()).isEqualByComparingTo("650.00");
        assertThat(banking.history(source, 0, 20).totalElements()).isEqualTo(3);
        assertThat(banking.history(target, 0, 20).content().getFirst().referenceId()).isEqualTo(result.referenceId());
    }

    @Test void failedTransfersLeaveBothBalancesAndHistoryUnchanged() {
        Long source = account(), target = account();
        banking.deposit(source, money("100.00"));
        long before = transactions.count();
        assertThatThrownBy(() -> banking.transfer(transfer(source, target, "100.01")))
                .isInstanceOf(ResponseStatusException.class).hasMessageContaining("Insufficient funds");
        assertThatThrownBy(() -> banking.transfer(transfer(source, Long.MAX_VALUE, "10.00")))
                .isInstanceOf(ResponseStatusException.class).hasMessageContaining("Account not found");
        assertThat(banking.get(source).balance()).isEqualByComparingTo("100.00");
        assertThat(banking.get(target).balance()).isEqualByComparingTo("0.00");
        assertThat(transactions.count()).isEqualTo(before);
    }

    @Test void invalidAmountsSelfTransfersAndBalanceOverflowAreRejected() {
        Long source = account(), target = account();
        for (String value : new String[]{"0", "-1", "1.001", "100000000000000000.00"}) {
            assertThatThrownBy(() -> banking.deposit(source, money(value))).isInstanceOf(ResponseStatusException.class);
        }
        assertThatThrownBy(() -> banking.transfer(transfer(source, source, "1.00"))).isInstanceOf(ResponseStatusException.class);
        banking.deposit(source, money("99999999999999999.99"));
        assertThatThrownBy(() -> banking.deposit(source, money("0.01"))).hasMessageContaining("limit exceeded");
        banking.deposit(target, money("1.00"));
        assertThatThrownBy(() -> banking.transfer(transfer(target, source, "0.01"))).hasMessageContaining("limit exceeded");
        assertThat(banking.get(target).balance()).isEqualByComparingTo("1.00");
    }

    @Test void closingRequiresZeroBalanceAndPreventsFurtherOperations() {
        Long source = account(), target = account();
        banking.deposit(source, money("1.00"));
        assertThatThrownBy(() -> banking.close(source)).hasMessageContaining("balance before closing");
        banking.withdraw(source, money("1.00"));
        assertThat(banking.close(source).status()).isEqualTo(Account.Status.CLOSED);
        assertThatThrownBy(() -> banking.deposit(source, money("1.00"))).hasMessageContaining("closed");
        assertThatThrownBy(() -> banking.withdraw(source, money("1.00"))).hasMessageContaining("closed");
        banking.deposit(target, money("2.00"));
        assertThatThrownBy(() -> banking.transfer(transfer(target, source, "1.00"))).hasMessageContaining("closed");
        assertThat(banking.history(source, 0, 20).totalElements()).isEqualTo(2);
        assertThatThrownBy(() -> customers.deleteCustomer(banking.get(source).customerId()))
                .isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
    }

    @Test void competingWithdrawalsCannotOverdraw() throws Exception {
        Long id = account();
        banking.deposit(id, money("100.00"));
        CountDownLatch start = new CountDownLatch(1);
        Callable<Boolean> withdraw = () -> {
            start.await();
            try { banking.withdraw(id, money("80.00")); return true; }
            catch (ResponseStatusException ex) {
                assertThat(ex.getReason()).isEqualTo("Insufficient funds");
                return false;
            }
        };
        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            Future<Boolean> first = pool.submit(withdraw), second = pool.submit(withdraw);
            start.countDown();
            assertThat(first.get(15, TimeUnit.SECONDS) ^ second.get(15, TimeUnit.SECONDS)).isTrue();
        }
        assertThat(banking.get(id).balance()).isEqualByComparingTo("20.00");
        assertThat(banking.history(id, 0, 20).totalElements()).isEqualTo(2);
    }

    @Test void oppositeTransfersCompleteWithoutLosingMoney() throws Exception {
        Long a = account(), b = account();
        banking.deposit(a, money("100.00"));
        banking.deposit(b, money("100.00"));
        CountDownLatch start = new CountDownLatch(1);
        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            Future<?> first = pool.submit(() -> { await(start); for (int i = 0; i < 10; i++) banking.transfer(transfer(a, b, "1.00")); });
            Future<?> second = pool.submit(() -> { await(start); for (int i = 0; i < 10; i++) banking.transfer(transfer(b, a, "1.00")); });
            start.countDown();
            first.get(20, TimeUnit.SECONDS);
            second.get(20, TimeUnit.SECONDS);
        }
        assertThat(banking.get(a).balance()).isEqualByComparingTo("100.00");
        assertThat(banking.get(b).balance()).isEqualByComparingTo("100.00");
        assertThat(banking.history(a, 0, 100).totalElements()).isEqualTo(21);
    }
    private void await(CountDownLatch latch) {
        try { latch.await(); } catch (InterruptedException ex) { Thread.currentThread().interrupt(); throw new IllegalStateException(ex); }
    }
}
