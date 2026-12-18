package com.springdemo.educationsystem;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.boot.test.context.SpringBootTest;

// Требует живую PostgreSQL, поэтому запускается только при RUN_DB_TESTS=true
@SpringBootTest
@EnabledIfEnvironmentVariable(named = "RUN_DB_TESTS", matches = "true")
class EducationSystemApplicationTests {

    @Test
    void contextLoads() {
    }

}
