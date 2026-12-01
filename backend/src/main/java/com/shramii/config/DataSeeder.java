package com.shramii.config;

import com.shramii.entity.Role;
import com.shramii.entity.User;
import com.shramii.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Public signup only creates CUSTOMER accounts, so ADMIN and AGENT accounts
 * are created here at startup (only if they do not exist yet).
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminEmail;
    private final String adminPassword;
    private final String demoPassword;

    public DataSeeder(UserRepository userRepository, PasswordEncoder passwordEncoder,
                      @Value("${app.seed.admin-email}") String adminEmail,
                      @Value("${app.seed.admin-password}") String adminPassword,
                      @Value("${app.seed.demo-password}") String demoPassword) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
        this.demoPassword = demoPassword;
    }

    @Override
    public void run(String... args) {
        createIfMissing("Admin", adminEmail, adminPassword, Role.ADMIN);
        createIfMissing("Ravi Agent", "agent1@shramii.com", demoPassword, Role.AGENT);
        createIfMissing("Sita Agent", "agent2@shramii.com", demoPassword, Role.AGENT);
        createIfMissing("Demo Customer", "customer@shramii.com", demoPassword, Role.CUSTOMER);
    }

    private void createIfMissing(String name, String email, String rawPassword, Role role) {
        if (!userRepository.existsByEmail(email)) {
            userRepository.save(new User(name, email, passwordEncoder.encode(rawPassword), role));
        }
    }
}
