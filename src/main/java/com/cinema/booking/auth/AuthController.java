package com.cinema.booking.auth;

import com.cinema.booking.auth.AuthDtos.AuthResponse;
import com.cinema.booking.auth.AuthDtos.LoginRequest;
import com.cinema.booking.auth.AuthDtos.RegisterRequest;
import com.cinema.booking.common.ApiException;
import com.cinema.booking.user.AppUser;
import com.cinema.booking.user.Role;
import com.cinema.booking.user.UserDtos.UserDto;
import com.cinema.booking.user.UserRepository;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Auth")
public class AuthController {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final TokenService tokens;

    public AuthController(UserRepository users, PasswordEncoder encoder, TokenService tokens) {
        this.users = users;
        this.encoder = encoder;
        this.tokens = tokens;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest req) {
        if (users.existsByUsername(req.username())) {
            throw new ApiException(HttpStatus.CONFLICT, "USERNAME_TAKEN", "Username already taken");
        }
        AppUser u = users.save(new AppUser(req.username(), encoder.encode(req.password()),
                req.fullName(), req.phone(), Role.USER));
        return new AuthResponse(tokens.issue(u), UserDto.of(u));
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest req) {
        AppUser u = users.findByUsername(req.username())
                .filter(x -> encoder.matches(req.password(), x.getPasswordHash()))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "BAD_CREDENTIALS",
                        "Wrong username or password"));
        return new AuthResponse(tokens.issue(u), UserDto.of(u));
    }
}
