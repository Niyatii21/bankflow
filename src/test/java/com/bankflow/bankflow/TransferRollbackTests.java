package com.bankflow.bankflow;

import com.bankflow.bankflow.dto.BankingDtos.*;
import com.bankflow.bankflow.entity.*;
import com.bankflow.bankflow.repository.BankTransactionRepository;
import com.bankflow.bankflow.service.*;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@SpringBootTest
@ActiveProfiles("test")
class TransferRollbackTests {
    @Autowired BankingService banking;
    @Autowired CustomerService customers;
    @MockitoSpyBean BankTransactionRepository transactions;

    @Test void journalFailureRollsBackBothBalanceChanges() {
        Customer c = customers.createCustomer(new Customer("Rollback Test", UUID.randomUUID() + "@example.com", null));
        Long source = banking.open(new OpenAccount(c.getId(), Account.Type.SAVINGS)).id();
        Long target = banking.open(new OpenAccount(c.getId(), Account.Type.CURRENT)).id();
        banking.deposit(source, new MoneyRequest(new BigDecimal("100.00"), null));
        long before = transactions.count();
        doThrow(new IllegalStateException("Simulated journal failure")).when(transactions).save(any(BankTransaction.class));
        assertThatThrownBy(() -> banking.transfer(new TransferRequest(source, target, new BigDecimal("30.00"), null)))
                .isInstanceOf(IllegalStateException.class);
        assertThat(banking.get(source).balance()).isEqualByComparingTo("100.00");
        assertThat(banking.get(target).balance()).isEqualByComparingTo("0.00");
        assertThat(transactions.count()).isEqualTo(before);
    }
}
