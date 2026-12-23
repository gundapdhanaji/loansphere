
package com.loanservicing.authservice.config;

import com.loanservicing.authservice.entity.Role;
import com.loanservicing.authservice.entity.User;
import com.loanservicing.authservice.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class TestUserInitializer {

    @Bean
    CommandLineRunner createTestUser(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {

        return args -> {
            String email = "dhanajigundap22@gmail.com";

            if (userRepository.existsByEmailIgnoreCase(email)) {
                System.out.println("Test user already exists.");
                return;
            }

            User user = new User();
            user.setEmail(email);
            user.setPasswordHash(
                    passwordEncoder.encode("TestPass@123")
            );
            user.setEnabled(true);
            user.setRole(Role.BORROWER);

            userRepository.save(user);

            System.out.println("Test user created: " + email);
        };
    }
}
