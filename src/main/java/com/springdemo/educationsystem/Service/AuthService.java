package com.springdemo.educationsystem.Service;

import com.springdemo.educationsystem.Entity.User;
import com.springdemo.educationsystem.Repository.UserRepository;
import com.springdemo.educationsystem.Security.JwtService;
import io.jsonwebtoken.Claims;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Аутентификация после реинжиниринга:
 * - пароли проверяются через BCrypt; старые записи с открытым паролем мигрируются лениво при входе;
 * - вместо UUID в HashMap выпускается JWT (stateless, переживает рестарт, проверяется любым инстансом).
 * Публичные методы (getUserId, isAdmin, getUserRole, isValidToken) сохранили сигнатуры,
 * чтобы не ломать контроллеры, которые ещё не переведены на AuthInterceptor.
 */
@Service
public class AuthService {
    private static final Logger logger = LoggerFactory.getLogger(AuthService.class);
    private static final Pattern BCRYPT = Pattern.compile("^\\$2[aby]?\\$\\d{2}\\$[./A-Za-z0-9]{53}$");

    private final UserRepository userRepository;
    private final GamificationService gamificationService;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository, GamificationService gamificationService,
                       PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.gamificationService = gamificationService;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public Map<String, Object> login(String email, String password) {
        logger.info("Login attempt for email: {}", email);

        User user = email == null ? null : userRepository.findByEmail(email).orElse(null);
        if (user != null && password != null && passwordMatches(user, password)) {
            String role = determineUserRole(user);
            String token = jwtService.generateToken(user.getId(), user.getEmail(), role);

            // АВТОМАТИЧЕСКАЯ ИНИЦИАЛИЗАЦИЯ СТАТИСТИКИ ДЛЯ СТУДЕНТОВ
            if ("student".equals(role)) {
                try {
                    gamificationService.initializeStudentStats(user.getId());
                } catch (Exception e) {
                    logger.warn("Could not initialize gamification stats for student {}: {}", user.getId(), e.getMessage());
                }
            }

            logger.info("User login successful, userId: {}, role: {}", user.getId(), role); // токен в лог не пишем
            return createLoginResponse(token, user.getId(), user.getEmail(),
                    user.getFirstName(), user.getLastName(), role);
        }

        logger.warn("Login failed for email: {}", email);
        throw new RuntimeException("Invalid credentials");
    }

    /**
     * BCrypt-хеш -> проверка через encoder.
     * Не BCrypt (наследие: пароль открытым текстом) -> сравнение за постоянное время и,
     * при совпадении, ленивая миграция: хешируем и сохраняем.
     */
    private boolean passwordMatches(User user, String rawPassword) {
        String stored = user.getPasswordHash();
        if (stored == null) {
            return false;
        }
        if (isBcryptHash(stored)) {
            return passwordEncoder.matches(rawPassword, stored);
        }
        boolean legacyMatch = MessageDigest.isEqual(
                stored.getBytes(StandardCharsets.UTF_8), rawPassword.getBytes(StandardCharsets.UTF_8));
        if (legacyMatch) {
            user.setPasswordHash(passwordEncoder.encode(rawPassword));
            userRepository.save(user);
            logger.info("Lazy password migration to BCrypt for userId: {}", user.getId());
        }
        return legacyMatch;
    }

    public static boolean isBcryptHash(String value) {
        return value != null && BCRYPT.matcher(value).matches();
    }

    private String determineUserRole(User user) {
        if (user.getRoles() == null || user.getRoles().isEmpty()) {
            return "unknown";
        }
        // Берем первую роль из списка (обычно у пользователя одна основная роль)
        return user.getRoles().get(0).getName();
    }

    private Map<String, Object> createLoginResponse(String token, Long userId, String email,
                                                    String firstName, String lastName, String role) {
        Map<String, Object> response = new HashMap<>();
        response.put("token", token);
        response.put("userId", userId);
        response.put("email", email);
        response.put("firstName", firstName);
        response.put("lastName", lastName);
        response.put("role", role);
        response.put("message", "Login successful");
        return response;
    }

    private Optional<Claims> claims(String token) {
        return jwtService.parse(token);
    }

    public boolean isAdmin(String token) {
        return "admin".equals(getUserRole(token));
    }

    public Long getUserId(String token) {
        return claims(token).map(c -> Long.valueOf(c.getSubject())).orElse(null);
    }

    public String getUserRole(String token) {
        return claims(token).map(c -> c.get("role", String.class)).orElse(null);
    }

    public boolean isValidToken(String token) {
        return claims(token).isPresent();
    }

    /**
     * JWT stateless: сервер не хранит сессию, поэтому logout = клиент удаляет токен,
     * а токен сам истекает через app.jwt.expiration-minutes. (Отзыв до истечения — через
     * общий denylist в Redis, это следующий шаг при выносе auth-сервиса.)
     */
    public void logout(String token) {
        logger.info("User logged out, userId: {}", getUserId(token));
    }
}
