
package com.infrastructure.monitoring;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class SuperAdminSetup {

    @Bean
    CommandLineRunner createSuperAdmin(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.super-admin.name}") String name,
            @Value("${app.super-admin.email}") String email,
            @Value("${app.super-admin.password}") String password,
            @Value("${app.super-admin.mobile}") String mobile) {

        return args -> {

            String normalizedEmail = email.trim().toLowerCase();

            if (userRepository.existsByEmail(normalizedEmail)) {
                return;
            }

            AppUser admin = new AppUser();
            admin.setFullName(name);
            admin.setEmail(normalizedEmail);
            admin.setMobileNumber(mobile);
            admin.setPassword(passwordEncoder.encode(password));
            admin.setRole("SUPER_ADMIN");
            admin.setApproved(true);

            userRepository.save(admin);

            System.out.println("Super Admin account created successfully.");
        };
    }
}
