package com.shopora.config;

import com.shopora.entity.User;
import com.shopora.repository.UserRepository;
import com.shopora.service.AuthService;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.util.Locale;
import java.util.UUID;

@Configuration
@Profile("provision-admin")
public class AdminProvisioning {
    @Bean
    ApplicationRunner createAdmin(Environment environment, UserRepository users,
                                  PasswordEncoder passwords, AuthService auth) {
        return args -> {
            String email = environment.getRequiredProperty("ADMIN_EMAIL").strip().toLowerCase(Locale.ROOT);
            String password = environment.getRequiredProperty("ADMIN_PASSWORD");
            if (email.length() > 190 || !email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")
                    || password.length() < 16 || auth.validatePasswordPolicy(password) != null) {
                throw new IllegalArgumentException("Set a valid ADMIN_EMAIL and strong ADMIN_PASSWORD (at least 16 characters).");
            }
            if (users.existsByEmailIgnoreCase(email)) {
                throw new IllegalStateException("Provisioning requires an unused administrator email.");
            }
            User user = new User();
            user.setId(UUID.randomUUID().toString());
            user.setName("SHOPORA Administrator");
            user.setEmail(email);
            user.setRole(User.Role.ROLE_ADMIN);
            user.setPasswordHash(passwords.encode(password));
            users.saveAndFlush(user);
        };
    }
}
