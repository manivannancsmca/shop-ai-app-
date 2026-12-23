package com.shop.identity.infrastructure;

import com.shop.identity.application.IdentityProperties;
import com.shop.identity.application.UserRepository;
import com.shop.identity.domain.Role;
import com.shop.identity.domain.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Creates the first admin at the first start, with the email and password from infra\.env. */
@Component
public class AdminUserCreator implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminUserCreator.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final IdentityProperties properties;

    public AdminUserCreator(UserRepository userRepository, PasswordEncoder passwordEncoder,
                            IdentityProperties properties) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.properties = properties;
    }

    @Override
    public void run(ApplicationArguments args) {
        String email = properties.adminEmail().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            return;
        }
        String passwordHash = passwordEncoder.encode(properties.adminPassword());
        userRepository.save(new User(email, passwordHash, "Shop admin", Role.ADMIN));
        log.info("Created the admin user");
    }
}
