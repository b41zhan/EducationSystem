package com.springdemo.educationsystem.Config;

import com.springdemo.educationsystem.Security.AdminPathGuard;
import com.springdemo.educationsystem.Security.AuthInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    /**
     * Публичные API-пути (без JWT).
     * /api/files/download/** — открывается через window.open/ссылку, куда нельзя передать заголовок
     * (оставлено как было; кандидат на подписанные ссылки).
     */
    public static final String[] PUBLIC_API_PATHS = {
            "/api/auth/login",
            "/api/auth/logout",
            "/api/files/download/**"
    };

    private final AuthInterceptor authInterceptor;
    private final AdminPathGuard adminPathGuard;

    public WebConfig(AuthInterceptor authInterceptor, AdminPathGuard adminPathGuard) {
        this.authInterceptor = authInterceptor;
        this.adminPathGuard = adminPathGuard;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(authInterceptor)
                .addPathPatterns("/api/**")
                .excludePathPatterns(PUBLIC_API_PATHS)
                .order(1);
        // 2-й уровень: роль admin для целых префиксов (после того как AuthInterceptor положил роль)
        registry.addInterceptor(adminPathGuard)
                .addPathPatterns(AdminPathGuard.PATHS)
                .order(2);
    }
}
