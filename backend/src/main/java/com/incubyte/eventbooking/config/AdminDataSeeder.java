package com.incubyte.eventbooking.config;

import com.incubyte.eventbooking.entity.Role;
import com.incubyte.eventbooking.entity.User;
import com.incubyte.eventbooking.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class AdminDataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminDataSeeder(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        String adminEmail = "admin@eventbooking.com";
        if (!userRepository.existsByEmailIgnoreCase(adminEmail)) {
            User admin = new User(
                    "System Admin",
                    adminEmail,
                    passwordEncoder.encode("Admin@123"),
                    Role.ADMIN
            );
            userRepository.save(admin);
        }
    }
}