package com.cinema.booking.auth;

import com.cinema.booking.user.UserDtos.UserDto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class AuthDtos {
    private AuthDtos() {}

    public record RegisterRequest(
            @NotBlank @Size(min = 3, max = 50) @Pattern(regexp = "[A-Za-z0-9_.-]+") String username,
            @NotBlank @Size(min = 6, max = 72) String password,
            @NotBlank @Size(max = 100) String fullName,
            @NotBlank @Size(max = 30) String phone) {}

    public record LoginRequest(@NotBlank String username, @NotBlank String password) {}

    public record AuthResponse(String token, UserDto user) {}
}
