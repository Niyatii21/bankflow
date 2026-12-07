package com.bankflow.bankflow.dto;

import com.bankflow.bankflow.entity.Customer;
import jakarta.validation.constraints.*;

public record CustomerRequest(
        @NotBlank @Size(max = 100) String fullName,
        @NotBlank @Email @Size(max = 150) String email,
        @Pattern(regexp = "^\\+?[0-9]{7,14}$", message = "Phone must contain 7 to 14 digits, optionally prefixed with +") String phone) {
    public Customer toCustomer() { return new Customer(fullName, email, phone); }
}
