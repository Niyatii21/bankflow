package com.bankflow.bankflow.security;

import com.bankflow.bankflow.entity.Customer;
import com.bankflow.bankflow.repository.CustomerRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class CurrentCustomer {
    private final CustomerRepository customers;
    private final boolean securityEnabled;

    public CurrentCustomer(CustomerRepository customers,
                           @Value("${bankflow.security.enabled:true}") boolean securityEnabled) {
        this.customers = customers;
        this.securityEnabled = securityEnabled;
    }

    public void requireOwner(Customer customer) {
        if (!securityEnabled) return;
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        String email = authentication.getName();
        if (!customer.getEmail().equalsIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not own this resource");
        }
    }

    public Customer requireAuthenticatedCustomer() {
        if (!securityEnabled) return null;
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        return customers.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authenticated customer not found"));
    }

    public boolean isSecurityEnabled() { return securityEnabled; }
}
