package com.springdemo.educationsystem.characterization;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.springdemo.educationsystem.Controller.AuthController;
import com.springdemo.educationsystem.Controller.TagController;
import com.springdemo.educationsystem.DTO.TagDTO;
import com.springdemo.educationsystem.Entity.Role;
import com.springdemo.educationsystem.Entity.User;
import com.springdemo.educationsystem.Repository.UserRepository;
import com.springdemo.educationsystem.Service.AuthService;
import com.springdemo.educationsystem.Service.GamificationService;
import com.springdemo.educationsystem.Service.TagService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Characterization tests: фиксируют наблюдаемое HTTP-поведение аутентификации,
 * чтобы реинжиниринг (BCrypt, JWT, интерцептор) его не сломал.
 * Работают без БД и сети: веб-слой (MockMvc) + реальный AuthService + Mockito-репозитории.
 */
@WebMvcTest(controllers = {AuthController.class, TagController.class})
// После реинжиниринга AuthService зависит от JwtService и PasswordEncoder — только wiring, проверки те же
@Import({AuthService.class, com.springdemo.educationsystem.Security.JwtService.class,
        com.springdemo.educationsystem.Config.PasswordConfig.class})
class AuthCharacterizationTest {

    static final String STUDENT_EMAIL = "student@test.kz";
    static final String TEACHER_EMAIL = "teacher@test.kz";
    static final String PASSWORD = "S3cret!";

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    @MockitoBean UserRepository userRepository;
    @MockitoBean GamificationService gamificationService;
    @MockitoBean TagService tagService;

    @BeforeEach
    void setUp() {
        // Пароль в "старом" формате (открытый текст) — на старом коде сравнивается equals,
        // на новом должен пройти через ленивую миграцию в BCrypt.
        User student = user(10L, STUDENT_EMAIL, "student");
        User teacher = user(20L, TEACHER_EMAIL, "teacher");
        when(userRepository.findByEmail(STUDENT_EMAIL)).thenReturn(Optional.of(student));
        when(userRepository.findByEmail(TEACHER_EMAIL)).thenReturn(Optional.of(teacher));
        when(userRepository.findByEmail("nobody@test.kz")).thenReturn(Optional.empty());
        when(userRepository.findById(10L)).thenReturn(Optional.of(student));
        when(userRepository.findById(20L)).thenReturn(Optional.of(teacher));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        when(tagService.getStudentTags(10L)).thenReturn(List.of(new TagDTO()));
    }

    private static User user(Long id, String email, String role) {
        User u = new User();
        u.setId(id);
        u.setEmail(email);
        u.setPasswordHash(PASSWORD);
        u.setFirstName("First");
        u.setLastName("Last");
        u.setRoles(List.of(new Role(role)));
        return u;
    }

    private String login(String email, String password) throws Exception {
        String body = mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(java.util.Map.of("email", email, "password", password))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode node = json.readTree(body);
        return node.get("token").asText();
    }

    // ---------- Логин ----------

    @Test
    void loginSuccess_returnsTokenAndUserInfo() throws Exception {
        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + STUDENT_EMAIL + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.userId").value(10))
                .andExpect(jsonPath("$.email").value(STUDENT_EMAIL))
                .andExpect(jsonPath("$.role").value("student"))
                .andExpect(jsonPath("$.message").value("Login successful"));
    }

    @Test
    void loginWrongPassword_returns400InvalidCredentials() throws Exception {
        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + STUDENT_EMAIL + "\",\"password\":\"wrong\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Login failed"))
                .andExpect(jsonPath("$.message").value("Invalid credentials"));
    }

    @Test
    void loginUnknownUser_returns400InvalidCredentials() throws Exception {
        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"nobody@test.kz\",\"password\":\"x\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid credentials"));
    }

    // ---------- /api/auth/me и /validate ----------

    @Test
    void me_withValidToken_returnsCurrentUser() throws Exception {
        String token = login(STUDENT_EMAIL, PASSWORD);
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.roles[0]").value("student"));
    }

    @Test
    void me_withoutToken_returns401() throws Exception {
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void me_withInvalidToken_returns401() throws Exception {
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer not-a-real-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void validate_withValidToken_returnsRoleAndUserId() throws Exception {
        String token = login(TEACHER_EMAIL, PASSWORD);
        mvc.perform(get("/api/auth/validate").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.role").value("teacher"))
                .andExpect(jsonPath("$.userId").value(20));
    }

    // ---------- Защищённый эндпоинт с проверкой роли: GET /api/tags/student/my ----------

    @Test
    void protectedEndpoint_withValidStudentToken_returns200() throws Exception {
        String token = login(STUDENT_EMAIL, PASSWORD);
        mvc.perform(get("/api/tags/student/my").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void protectedEndpoint_withoutToken_isRejectedWith4xx() throws Exception {
        // Старый код: заголовок обязателен (@RequestHeader) -> 400 от Spring.
        // Фиксируем только "запрос отклонён, данных нет".
        mvc.perform(get("/api/tags/student/my"))
                .andExpect(status().is4xxClientError());
    }

    @Test
    void protectedEndpoint_withInvalidToken_returns401() throws Exception {
        mvc.perform(get("/api/tags/student/my").header("Authorization", "Bearer forged"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void protectedEndpoint_withWrongRole_returns403() throws Exception {
        String token = login(TEACHER_EMAIL, PASSWORD);
        mvc.perform(get("/api/tags/student/my").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("Only students can access tags"));
    }

    @Test
    void logout_returns200() throws Exception {
        String token = login(STUDENT_EMAIL, PASSWORD);
        mvc.perform(post("/api/auth/logout").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Logged out successfully"));
    }
}
