package com.springdemo.educationsystem.Security;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface RequireRole {

    // Достаточно любой из перечисленных ролей
    String[] value();

    // Настраиваемый текст, чтобы сохранить прежние сообщения 403 в API
    String message() default "Access denied";
}
