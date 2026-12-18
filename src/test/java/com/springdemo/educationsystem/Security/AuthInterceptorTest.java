package com.springdemo.educationsystem.Security;

import com.springdemo.educationsystem.Config.PasswordConfig;
import com.springdemo.educationsystem.Controller.AdminController;
import com.springdemo.educationsystem.Controller.AuthController;
import com.springdemo.educationsystem.Controller.NotificationController;
import com.springdemo.educationsystem.Controller.TagController;
import com.springdemo.educationsystem.Repository.UserRepository;
import com.springdemo.educationsystem.Service.AuthService;
import com.springdemo.educationsystem.Service.GamificationService;
import com.springdemo.educationsystem.Service.NotificationService;
import com.springdemo.educationsystem.Service.TagService;
import com.springdemo.educationsystem.Service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Централизованная проверка токена и ролей (AuthInterceptor + @RequireRole). */
@WebMvcTest(controllers = {AuthController.class, TagController.class, NotificationController.class, AdminController.class})
@Import({AuthService.class, JwtService.class, PasswordConfig.class})
@TestPropertySource(properties = "app.jwt.secret=interceptor-test-secret-interceptor-test-1")
class AuthInterceptorTest {

    @Autowired MockMvc mvc;
    @Autowired JwtService jwt;

    @MockitoBean UserRepository userRepository;
    @MockitoBean GamificationService gamificationService;
    @MockitoBean TagService tagService;
    @MockitoBean NotificationService notificationService;
    @MockitoBean UserService userService;

    private String bearer(Long id, String role) {
        return "Bearer " + jwt.generateToken(id, role + "@t.kz", role);
    }

    @Test
    void protectedEndpointWithoutToken_isNow401() {
        // было 400 (MissingRequestHeader) — теперь единообразный 401 от интерцептора
        assertStatus(get("/api/tags/student/my"), 401);
        assertStatus(get("/api/notifications"), 401);
    }

    @Test
    void loginIsPublic() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"x@y.kz\",\"password\":\"p\"}"))
                .andExpect(status().isBadRequest()); // дошли до контроллера, а не 401
    }

    @Test
    void userIdComesFromJwtNotFromClient() throws Exception {
        when(notificationService.getUnreadCount(55L)).thenReturn(3L);
        mvc.perform(get("/api/notifications/unread-count").header("Authorization", bearer(55L, "student")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(3));
        verify(notificationService).getUnreadCount(55L);
    }

    @Test
    void rawTokenWithoutBearerPrefixStillAccepted() throws Exception {
        String raw = jwt.generateToken(55L, "s@t.kz", "student");
        mvc.perform(get("/api/notifications").header("Authorization", raw)).andExpect(status().isOk());
    }

    @Test
    void forgedOrExpiredLookingTokenIs401WithJsonError() throws Exception {
        mvc.perform(get("/api/notifications").header("Authorization", "Bearer eyJhbGciOiJIUzI1NiJ9.e30.xxx"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Authentication required"));
    }

    @Test
    void adminController_requiresAdminRole() throws Exception {
        mvc.perform(post("/api/admin/register/parent").header("Authorization", bearer(5L, "teacher"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("Access denied. Admin rights required."));
        verifyNoInteractions(userService);
    }

    @Test
    void adminController_adminIdTakenFromToken() throws Exception {
        mvc.perform(put("/api/admin/users/9").header("Authorization", bearer(1L, "admin"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"n@t.kz\"}"));
        verify(userService).updateUser(eq(9L), any(), eq(1L));
    }

    @Test
    void roleOnMethod_studentOk_teacherForbidden() throws Exception {
        when(tagService.getStudentTags(3L)).thenReturn(List.of());
        mvc.perform(get("/api/tags/student/my").header("Authorization", bearer(3L, "student")))
                .andExpect(status().isOk());
        mvc.perform(put("/api/tags/student/update").header("Authorization", bearer(4L, "teacher"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"tagIds\":[1]}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("Only students can update tags"));
    }

    @Test
    void corsPreflightIsNotBlocked() throws Exception {
        mvc.perform(options("/api/notifications")
                        .header("Origin", "http://localhost:3000")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isOk());
    }

    private void assertStatus(org.springframework.test.web.servlet.RequestBuilder rb, int code) {
        try {
            mvc.perform(rb).andExpect(status().is(code));
        } catch (Exception e) {
            throw new AssertionError(e);
        }
    }
}
