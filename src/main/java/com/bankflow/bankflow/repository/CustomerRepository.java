package com.bankflow.bankflow.repository;

import com.bankflow.bankflow.entity.Customer;
import org.springframework.data.jpa.repository.JpaRepository;
//connects Java code to database operations.
//CustomerRepository is a Spring Data JPA repository interface that extends JpaRepository.
// It provides built-in CRUD operations for
// the Customer entity and allows the application to interact with the database
// without writing basic SQL queries manually.
//database operation layer for
public interface CustomerRepository extends JpaRepository<Customer, Long> {
    boolean existsByEmail(String email);
    java.util.Optional<Customer> findByEmail(String email);
}
