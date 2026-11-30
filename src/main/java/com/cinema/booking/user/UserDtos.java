package com.cinema.booking.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class UserDtos {
    private UserDtos() {}

    public record UserDto(Long id, String username, String fullName, String phone, Role role, long version) {
        public static UserDto of(AppUser u) {
            return new UserDto(u.getId(), u.getUsername(), u.getFullName(), u.getPhone(), u.getRole(), u.getVersion());
        }
    }

    /** {@code version} is the value the client last saw; a stale one gives 409. */
    public record UpdateProfileRequest(
            @NotBlank @Size(max = 100) String fullName,
            @NotBlank @Size(max = 30) String phone,
            @NotNull Long version) {}
}
