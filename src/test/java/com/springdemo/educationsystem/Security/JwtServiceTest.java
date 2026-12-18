package com.springdemo.educationsystem.Security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    static final String SECRET = "test-secret-test-secret-test-secret-123456";

    @Test
    void generatedTokenCarriesUserIdEmailAndRole() {
        JwtService jwt = new JwtService(SECRET, 60);
        String token = jwt.generateToken(42L, "a@b.kz", "teacher");

        Claims c = jwt.parse(token).orElseThrow();
        assertThat(c.getSubject()).isEqualTo("42");
        assertThat(c.get("email", String.class)).isEqualTo("a@b.kz");
        assertThat(c.get("role", String.class)).isEqualTo("teacher");
        assertThat(c.getExpiration()).isAfter(new Date());
    }

    @Test
    void tokenIsValidOnAnotherInstanceWithSameSecret() {
        // без общей памяти: токен проверяется на любом инстансе с тем же секретом
        String token = new JwtService(SECRET, 60).generateToken(1L, "x@y.kz", "admin");
        assertThat(new JwtService(SECRET, 60).parse(token)).isPresent();
    }

    @Test
    void tokenSignedWithOtherSecretIsRejected() {
        String token = new JwtService("another-secret-another-secret-another-1", 60).generateToken(1L, "x", "admin");
        assertThat(new JwtService(SECRET, 60).parse(token)).isEmpty();
    }

    @Test
    void tamperedTokenIsRejected() {
        JwtService jwt = new JwtService(SECRET, 60);
        String token = jwt.generateToken(1L, "x@y.kz", "student");
        String[] parts = token.split("\\.");
        // подменяем payload на role=admin, подпись оставляем старой
        String forgedPayload = java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(
                "{\"iss\":\"education-system\",\"sub\":\"1\",\"role\":\"admin\"}".getBytes(StandardCharsets.UTF_8));
        assertThat(jwt.parse(parts[0] + "." + forgedPayload + "." + parts[2])).isEmpty();
    }

    @Test
    void expiredTokenIsRejected() {
        String expired = Jwts.builder()
                .issuer(JwtService.ISSUER).subject("1").claim("role", "admin")
                .issuedAt(Date.from(Instant.now().minusSeconds(7200)))
                .expiration(Date.from(Instant.now().minusSeconds(3600)))
                .signWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8)))
                .compact();
        assertThat(new JwtService(SECRET, 60).parse(expired)).isEmpty();
    }

    @Test
    void garbageAndOldUuidTokensAreRejected() {
        JwtService jwt = new JwtService(SECRET, 60);
        assertThat(jwt.parse(null)).isEmpty();
        assertThat(jwt.parse("")).isEmpty();
        assertThat(jwt.parse("15a6b84d-6085-48db-a3e5-8dd88dbe259f")).isEmpty();
    }

    @Test
    void tooShortSecretFailsFast() {
        assertThatThrownBy(() -> new JwtService("short", 60)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void emptySecretFallsBackToRandomKey() {
        JwtService jwt = new JwtService("", 60);
        assertThat(jwt.parse(jwt.generateToken(1L, "x", "student"))).isPresent();
    }
}
