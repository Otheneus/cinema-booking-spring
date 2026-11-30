package com.cinema.booking.user;

import com.cinema.booking.config.AdminProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Creates the admin account on first start. */
@Component
public class AdminSeeder implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(AdminSeeder.class);

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final AdminProperties admin;

    public AdminSeeder(UserRepository users, PasswordEncoder encoder, AdminProperties admin) {
        this.users = users;
        this.encoder = encoder;
        this.admin = admin;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (admin.username() == null || admin.password() == null || users.existsByUsername(admin.username())) {
            return;
        }
        users.save(new AppUser(admin.username(), encoder.encode(admin.password()), "Administrator", "-", Role.ADMIN));
        log.info("Created admin user '{}'", admin.username());
    }
}
