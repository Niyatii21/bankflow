package com.bankflow.bankflow.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class AuthDtos {
    private AuthDtos() {}

    public record RegisterRequest(
            @NotBlank @Size(max = 100) String fullName,
            @NotBlank @Email @Size(max = 150) String email,
            @Pattern(regexp = "^\\+?[0-9]{7,14}$", message = "Phone must contain 7 to 14 digits, optionally prefixed with +") String phone,
            @NotBlank @Size(min = 8, max = 72, message = "Password must contain 8 to 72 characters") String password) {}

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password) {}

    public record AuthResponse(String accessToken, String tokenType, long expiresInSeconds,
                               Long customerId, String email) {}
}
