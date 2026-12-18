package com.springdemo.educationsystem.Security;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;
import java.util.Arrays;
import java.util.Map;
import java.util.Optional;

/**
 * Единая точка проверки JWT для всех /api/** (кроме публичных путей из WebConfig).
 * - нет/неверный/просроченный токен -> 401 {"error":"Authentication required"}
 * - есть @RequireRole и роль не подходит -> 403 {"error": message}
 * - иначе кладёт userId/role/email в атрибуты запроса: контроллер берёт их через
 *   {@code @RequestAttribute(AuthInterceptor.USER_ID) Long userId}.
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    public static final String USER_ID = "auth.userId";
    public static final String ROLE = "auth.role";
    public static final String EMAIL = "auth.email";

    private final JwtService jwtService;
    private final ObjectMapper objectMapper;

    public AuthInterceptor(JwtService jwtService, ObjectMapper objectMapper) {
        this.jwtService = jwtService;
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true; // CORS preflight не несёт Authorization
        }

        Optional<Claims> claims = jwtService.parse(extractToken(request.getHeader("Authorization")));
        if (claims.isEmpty()) {
            write(response, HttpServletResponse.SC_UNAUTHORIZED, "Authentication required");
            return false;
        }

        Claims c = claims.get();
        String role = c.get("role", String.class);
        request.setAttribute(USER_ID, Long.valueOf(c.getSubject()));
        request.setAttribute(ROLE, role);
        request.setAttribute(EMAIL, c.get("email", String.class));

        if (handler instanceof HandlerMethod hm) {
            RequireRole required = hm.getMethodAnnotation(RequireRole.class);
            if (required == null) {
                required = hm.getBeanType().getAnnotation(RequireRole.class);
            }
            if (required != null && Arrays.stream(required.value()).noneMatch(r -> r.equals(role))) {
                write(response, HttpServletResponse.SC_FORBIDDEN, required.message());
                return false;
            }
        }
        return true;
    }

    /** Совместимо со старым extractToken: принимает "Bearer x" и "x". */
    static String extractToken(String header) {
        if (header == null) {
            return null;
        }
        return header.startsWith("Bearer ") ? header.substring(7).trim() : header.trim();
    }

    private void write(HttpServletResponse response, int status, String error) throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        objectMapper.writeValue(response.getWriter(), Map.of("error", error));
    }
}
