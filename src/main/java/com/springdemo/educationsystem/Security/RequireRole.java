package com.springdemo.educationsystem.Security;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Декларативная проверка роли вместо ручного
 * {@code if (!"student".equals(authService.getUserRole(token))) return 403}.
 * Обрабатывается {@link AuthInterceptor}. Можно ставить на метод или на весь контроллер.
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface RequireRole {

    /** Допустимые роли (любая из). */
    String[] value();

    /** Текст ошибки в ответе 403 — оставлен настраиваемым, чтобы сохранить старые сообщения API. */
    String message() default "Access denied";
}
