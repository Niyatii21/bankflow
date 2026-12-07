package com.bankflow.bankflow.repository;

import com.bankflow.bankflow.entity.BankTransaction;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.*;

public interface BankTransactionRepository extends JpaRepository<BankTransaction, Long> {
    @Query("select t from BankTransaction t where t.source.id = :id or t.target.id = :id")
    Page<BankTransaction> history(@Param("id") Long accountId, Pageable pageable);
}
