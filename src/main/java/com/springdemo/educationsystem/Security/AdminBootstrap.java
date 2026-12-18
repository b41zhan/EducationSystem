package com.springdemo.educationsystem.Security;

import com.springdemo.educationsystem.Entity.Role;
import com.springdemo.educationsystem.Entity.User;
import com.springdemo.educationsystem.Repository.RoleRepository;
import com.springdemo.educationsystem.Repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;

/**
 * Замена захардкоженного admin@school.kz/admin: при старте создаёт администратора
 * из ADMIN_EMAIL / ADMIN_PASSWORD, только если переменные заданы и такого пользователя ещё нет.
 * Существующих пользователей не трогает и пароли не перезаписывает.
 */
@Component
public class AdminBootstrap implements ApplicationRunner {

    private static final Logger logger = LoggerFactory.getLogger(AdminBootstrap.class);

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminEmail;
    private final String adminPassword;

    public AdminBootstrap(UserRepository userRepository, RoleRepository roleRepository,
                          PasswordEncoder passwordEncoder,
                          @Value("${app.admin.email:}") String adminEmail,
                          @Value("${app.admin.password:}") String adminPassword) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (adminEmail.isBlank() || adminPassword.isBlank()) {
            logger.info("ADMIN_EMAIL/ADMIN_PASSWORD not set: admin bootstrap skipped");
            return;
        }
        if (userRepository.existsByEmail(adminEmail)) {
            logger.info("Admin bootstrap: user {} already exists, nothing to do", adminEmail);
            return;
        }
        Role adminRole = roleRepository.findByName("admin")
                .orElseGet(() -> roleRepository.save(new Role("admin")));

        User admin = new User();
        admin.setEmail(adminEmail);
        admin.setPasswordHash(passwordEncoder.encode(adminPassword));
        admin.setFirstName("Admin");
        admin.setLastName("System");
        admin.setCreatedAt(LocalDateTime.now());
        admin.setRoles(new ArrayList<>());
        admin.getRoles().add(adminRole);
        userRepository.save(admin);
        logger.info("Admin bootstrap: created admin user {}", adminEmail);
    }
}
