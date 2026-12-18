package com.springdemo.educationsystem.Security;

import com.springdemo.educationsystem.Config.PasswordConfig;
import com.springdemo.educationsystem.Controller.AdminSchoolStructureController;
import com.springdemo.educationsystem.Controller.UserController;
import com.springdemo.educationsystem.DTO.UserDTO;
import com.springdemo.educationsystem.Repository.UserRepository;
import com.springdemo.educationsystem.Service.AdminSchoolStructureService;
import com.springdemo.educationsystem.Service.AuthService;
import com.springdemo.educationsystem.Service.GamificationService;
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
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Роль admin для /api/admin/** и /api/users/** (кроме GET /api/users/{id}, который нужен чату). */
@WebMvcTest(controllers = {UserController.class, AdminSchoolStructureController.class})
@Import({AuthService.class, JwtService.class, PasswordConfig.class})
@TestPropertySource(properties = "app.jwt.secret=admin-path-guard-test-secret-0123456789")
class AdminPathGuardTest {

    @Autowired MockMvc mvc;
    @Autowired JwtService jwt;

    @MockitoBean UserRepository userRepository;
    @MockitoBean GamificationService gamificationService;
    @MockitoBean UserService userService;
    @MockitoBean AdminSchoolStructureService adminSchoolStructureService;

    private String bearer(String role) {
        return "Bearer " + jwt.generateToken(1L, role + "@t.kz", role);
    }

    @Test
    void usersList_teacherForbidden_adminAllowed() throws Exception {
        when(userService.getAllUsers()).thenReturn(List.of());
        mvc.perform(get("/api/users").header("Authorization", bearer("teacher")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("Access denied. Admin rights required."));
        mvc.perform(get("/api/users").header("Authorization", bearer("admin")))
                .andExpect(status().isOk());
    }

    @Test
    void createUser_studentForbidden_serviceNotCalled() throws Exception {
        mvc.perform(post("/api/users/teachers").header("Authorization", bearer("student"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"x@y.kz\"}"))
                .andExpect(status().isForbidden());
        verify(userService, never()).registerTeacher(any());
    }

    @Test
    void userById_isAvailableToAnyAuthenticatedRole_forChat() throws Exception {
        UserDTO dto = new UserDTO();
        dto.setId(5L);
        when(userService.getUserById(5L)).thenReturn(dto);
        for (String role : List.of("student", "teacher", "parent", "admin")) {
            mvc.perform(get("/api/users/5").header("Authorization", bearer(role)))
                    .andExpect(status().isOk());
        }
    }

    @Test
    void userById_stillRequiresToken() throws Exception {
        mvc.perform(get("/api/users/5")).andExpect(status().isUnauthorized());
    }

    @Test
    void adminStructure_nonAdminForbidden() throws Exception {
        mvc.perform(get("/api/admin/structure/schools/1/classes").header("Authorization", bearer("parent")))
                .andExpect(status().isForbidden());
        verifyNoInteractions(adminSchoolStructureService);
    }
}
