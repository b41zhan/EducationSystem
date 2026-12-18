package com.springdemo.educationsystem.Security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;
import java.util.Map;
import java.util.regex.Pattern;

// Страховка: эндпоинт под этими путями закрыт, даже если на нём забыли @RequireRole
@Component
public class AdminPathGuard implements HandlerInterceptor {

    public static final String[] PATHS = {"/api/admin/**", "/api/users/**", "/api/users"};
    static final String MESSAGE = "Access denied. Admin rights required.";
    // GET /api/users/{id} нужен чату у любой роли, чтобы показать имя собеседника
    private static final Pattern USER_BY_ID = Pattern.compile("^/api/users/\\d+/?$");

    private final ObjectMapper objectMapper;

    public AdminPathGuard(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String path = request.getRequestURI().substring(request.getContextPath().length());
        if ("GET".equalsIgnoreCase(request.getMethod()) && USER_BY_ID.matcher(path).matches()) {
            return true;
        }
        if ("admin".equals(request.getAttribute(AuthInterceptor.ROLE))) {
            return true;
        }
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        objectMapper.writeValue(response.getWriter(), Map.of("error", MESSAGE));
        return false;
    }
}
