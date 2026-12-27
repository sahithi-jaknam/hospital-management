package com.hospital.auth;

import com.hospital.model.Role;
import com.hospital.model.User;
import jakarta.validation.constraints.*;

import java.time.LocalDate;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record LoginRequest(
            @NotBlank(message = "Enter your email") String email,
            @NotBlank(message = "Enter your password") String password) {
    }

    public record RegisterRequest(
            @NotBlank(message = "Enter your full name")
            @Size(max = 100, message = "Name is too long") String fullName,

            @NotBlank(message = "Enter your email")
            @Email(message = "Enter a valid email") String email,

            // BCrypt only accepts 72 bytes, so keep to printable ASCII
            @NotNull(message = "Enter a password")
            @Size(min = 8, max = 72, message = "Use 8 to 72 characters")
            @Pattern(regexp = "[ -~]*", message = "Use only letters, numbers and common symbols") String password,

            @NotBlank(message = "Enter your phone number")
            @Pattern(regexp = "|\\+?[0-9 ]{7,15}", message = "Enter a valid phone number") String phone,

            @NotNull(message = "Enter your date of birth")
            @Past(message = "Date of birth must be in the past") LocalDate dateOfBirth) {
    }

    public record UserResponse(Long id, String fullName, String email, Role role) {

        static UserResponse from(User user) {
            return new UserResponse(user.getId(), user.getFullName(), user.getEmail(), user.getRole());
        }
    }

    public record AuthResponse(String token, UserResponse user) {
    }
}
