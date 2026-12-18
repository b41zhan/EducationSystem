package com.springdemo.educationsystem.Service;

import com.springdemo.educationsystem.Entity.Role;
import com.springdemo.educationsystem.Entity.User;
import com.springdemo.educationsystem.Repository.UserRepository;
import com.springdemo.educationsystem.Security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Unit-тесты BCrypt-проверки, ленивой миграции и JWT-методов AuthService (чистый Mockito). */
class AuthServicePasswordTest {

    UserRepository repo = mock(UserRepository.class);
    BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4); // низкая стоимость — быстрые тесты
    JwtService jwt = new JwtService("unit-test-secret-unit-test-secret-1234567", 60);
    AuthService auth = new AuthService(repo, mock(GamificationService.class), encoder, jwt);

    User user;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setId(7L);
        user.setEmail("t@school.kz");
        user.setFirstName("T");
        user.setLastName("T");
        user.setRoles(List.of(new Role("teacher")));
        when(repo.findByEmail("t@school.kz")).thenReturn(Optional.of(user));
    }

    @Test
    void bcryptHashFromDb_loginWithRealPassword() {
        user.setPasswordHash(encoder.encode("realPass"));
        Map<String, Object> r = auth.login("t@school.kz", "realPass");
        assertThat(r.get("role")).isEqualTo("teacher");
        verify(repo, never()).save(any());
    }

    @Test
    void bcrypt2bPrefixFromLaterVersionIsSupported() {
        // в БД хеши вида $2b$10$... (сгенерированы не Spring'ом)
        String hash2a = new BCryptPasswordEncoder(10).encode("pwd123");
        user.setPasswordHash("$2b$" + hash2a.substring(4));
        assertThat(auth.login("t@school.kz", "pwd123")).containsKey("token");
    }

    @Test
    void bcryptHashFromDb_enteringTheHashItselfNoLongerWorks() {
        String hash = encoder.encode("realPass");
        user.setPasswordHash(hash);
        assertThatThrownBy(() -> auth.login("t@school.kz", hash)).hasMessage("Invalid credentials");
    }

    @Test
    void bcryptHashFromDb_wrongPasswordRejected() {
        user.setPasswordHash(encoder.encode("realPass"));
        assertThatThrownBy(() -> auth.login("t@school.kz", "nope")).hasMessage("Invalid credentials");
    }

    @Test
    void legacyPlaintext_correctPassword_isMigratedToBcrypt() {
        user.setPasswordHash("legacy123");
        auth.login("t@school.kz", "legacy123");

        verify(repo).save(user);
        assertThat(AuthService.isBcryptHash(user.getPasswordHash())).isTrue();
        assertThat(encoder.matches("legacy123", user.getPasswordHash())).isTrue();
    }

    @Test
    void legacyPlaintext_wrongPassword_isNotMigrated() {
        user.setPasswordHash("legacy123");
        assertThatThrownBy(() -> auth.login("t@school.kz", "x")).hasMessage("Invalid credentials");
        verify(repo, never()).save(any());
        assertThat(user.getPasswordHash()).isEqualTo("legacy123");
    }

    @Test
    void afterMigration_secondLoginUsesBcrypt() {
        user.setPasswordHash("legacy123");
        auth.login("t@school.kz", "legacy123");
        auth.login("t@school.kz", "legacy123");
        verify(repo, times(1)).save(user); // мигрировали ровно один раз
    }

    @Test
    void nullPasswordIsRejected() {
        user.setPasswordHash(encoder.encode("p"));
        assertThatThrownBy(() -> auth.login("t@school.kz", null)).hasMessage("Invalid credentials");
    }

    @Test
    void tokenMethodsReadClaimsFromJwt() {
        user.setPasswordHash(encoder.encode("p"));
        String token = (String) auth.login("t@school.kz", "p").get("token");

        assertThat(auth.isValidToken(token)).isTrue();
        assertThat(auth.getUserId(token)).isEqualTo(7L);
        assertThat(auth.getUserRole(token)).isEqualTo("teacher");
        assertThat(auth.isAdmin(token)).isFalse();

        assertThat(auth.isValidToken("garbage")).isFalse();
        assertThat(auth.getUserId("garbage")).isNull();
        assertThat(auth.getUserRole(null)).isNull();
    }

    @Test
    void bcryptDetection() {
        assertThat(AuthService.isBcryptHash(encoder.encode("x"))).isTrue();
        assertThat(AuthService.isBcryptHash("admin")).isFalse();
        assertThat(AuthService.isBcryptHash("$2b$10$short")).isFalse();
        assertThat(AuthService.isBcryptHash(null)).isFalse();
    }
}
