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
import org.springframework.transaction.support.TransactionTemplate;
import java.util.Locale;
import java.util.UUID;

@Configuration
@Profile("provision-admin")
public class AdminProvisioning {
    @Bean
    ApplicationRunner createAdmin(Environment environment, UserRepository users,
                                  PasswordEncoder passwords, AuthService auth,
                                  TransactionTemplate transactions) {
        return args -> {
            String email = environment.getRequiredProperty("ADMIN_EMAIL").strip().toLowerCase(Locale.ROOT);
            String password = environment.getRequiredProperty("ADMIN_PASSWORD");
            if (email.length() > 190 || !email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")
                    || password.length() < 16 || auth.validatePasswordPolicy(password) != null) {
                throw new IllegalArgumentException("Set a valid ADMIN_EMAIL and strong ADMIN_PASSWORD (at least 16 characters).");
            }
            boolean promote = environment.getProperty("app.admin.promote-customer", Boolean.class, false);
            String passwordHash = passwords.encode(password);
            transactions.executeWithoutResult(status -> {
                User user;
                if (promote) {
                    user = users.lockByEmail(email)
                            .filter(account -> account.getRole() == User.Role.ROLE_CUSTOMER)
                            .orElseThrow(() -> new IllegalStateException("Promotion requires an existing customer account."));
                    user.revokeSessions();
                    user.setOtpHash(null);
                    user.setOtpExpiresAt(null);
                    user.setOtpUsed(false);
                    user.setOtpAttempts(0);
                    user.setLastOtpSentAt(null);
                    user.setResetTokenHash(null);
                    user.setResetTokenExpiresAt(null);
                } else {
                    if (users.existsByEmailIgnoreCase(email)) {
                        throw new IllegalStateException("Provisioning requires an unused administrator email.");
                    }
                    user = new User();
                    user.setId(UUID.randomUUID().toString());
                    user.setName("SHOPORA Administrator");
                    user.setEmail(email);
                }
                user.setRole(User.Role.ROLE_ADMIN);
                user.setPasswordHash(passwordHash);
                users.saveAndFlush(user);
            });
        };
    }
}
