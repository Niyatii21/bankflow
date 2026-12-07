package com.bankflow.bankflow.service;

import com.bankflow.bankflow.dto.AuthDtos.*;
import com.bankflow.bankflow.entity.Customer;
import com.bankflow.bankflow.repository.CustomerRepository;
import com.bankflow.bankflow.security.JwtService;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class AuthService {
    private final CustomerRepository customers;
    private final PasswordEncoder passwords;
    private final JwtService jwt;

    public AuthService(CustomerRepository customers, PasswordEncoder passwords, JwtService jwt) {
        this.customers = customers;
        this.passwords = passwords;
        this.jwt = jwt;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = request.email().strip().toLowerCase(Locale.ROOT);
        if (customers.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A customer with this email already exists");
        }
        Customer customer = new Customer(request.fullName().strip(), email, request.phone());
        customer.setPasswordHash(passwords.encode(request.password()));
        Customer saved = customers.save(customer);
        return response(saved);
    }

    public AuthResponse login(LoginRequest request) {
        String email = request.email().strip().toLowerCase(Locale.ROOT);
        Customer customer = customers.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));
        if (customer.getPasswordHash() == null || !passwords.matches(request.password(), customer.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }
        return response(customer);
    }

    private AuthResponse response(Customer customer) {
        return new AuthResponse(jwt.create(customer.getEmail()), "Bearer", jwt.expirationSeconds(),
                customer.getId(), customer.getEmail());
    }
}
