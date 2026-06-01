package com.scoreverse.common.config;

import com.scoreverse.identity.domain.UserEntity;
import com.scoreverse.identity.domain.UserRole;
import com.scoreverse.identity.domain.UserStatus;
import com.scoreverse.identity.infrastructure.UserRepository;
import java.time.Instant;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class DataInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    @Value("${scoreverse.admin.email:admin@scoreverse.local}")
    private String adminEmail;

    @Value("${scoreverse.admin.password:Admin@1234}")
    private String adminPassword;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (userRepository.existsByEmail(adminEmail)) {
            return;
        }
        Instant now = Instant.now();
        UserEntity admin = new UserEntity();
        admin.setId(UUID.randomUUID());
        admin.setEmail(adminEmail);
        admin.setPasswordHash(passwordEncoder.encode(adminPassword));
        admin.setRole(UserRole.ADMIN);
        admin.setStatus(UserStatus.ACTIVE);
        admin.setCreatedAt(now);
        admin.setUpdatedAt(now);
        userRepository.save(admin);
        log.info("===================================================");
        log.info("  Admin account created");
        log.info("  Email   : {}", adminEmail);
        log.info("  Password: {} (override via ADMIN_PASSWORD env)", adminPassword);
        log.info("===================================================");
    }
}
