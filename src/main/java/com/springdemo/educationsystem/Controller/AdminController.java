package com.springdemo.educationsystem.Controller;

import com.springdemo.educationsystem.DTO.RegisterParentRequest;
import com.springdemo.educationsystem.DTO.UpdateUserDTO;
import com.springdemo.educationsystem.DTO.UserDTO;
import com.springdemo.educationsystem.Entity.User;
import com.springdemo.educationsystem.Security.AuthInterceptor;
import com.springdemo.educationsystem.Security.RequireRole;
import com.springdemo.educationsystem.Service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
@CrossOrigin("*")
@RequireRole(value = "admin", message = "Access denied. Admin rights required.") // весь контроллер — только админ
public class AdminController {
    private static final Logger logger = LoggerFactory.getLogger(AdminController.class);
    private final UserService userService;
    public AdminController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping("/register/teacher")
    public ResponseEntity<?> registerTeacher(
            @RequestBody User user,
            @RequestParam Long schoolId
    ) {

        logger.info("Received register teacher request for email: {}", user.getEmail());
        logger.info("SchoolId: {}", schoolId);

        try {
            logger.info("Attempting to register teacher: {}", user.getEmail());
            UserDTO result = userService.registerTeacher(user, schoolId); // ✅ ВОТ ТУТ МЕНЯЕМ
            logger.info("Teacher registered successfully: {}", result.getEmail());
            return ResponseEntity.ok(result);

        } catch (Exception e) {
            logger.error("Error registering teacher: {}", e.getMessage(), e);
            return ResponseEntity.badRequest().body("Error: " + e.getMessage());
        }
    }




    @PostMapping("/register/student")
    public ResponseEntity<?> registerStudent(
            @RequestBody User user,
            @RequestParam Long classId) {

        logger.info("Received register student request for email: {}, classId: {}", user.getEmail(), classId);

        try {
            UserDTO result = userService.registerStudent(user, classId);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            logger.error("Error registering student: {}", e.getMessage(), e);
            return ResponseEntity.badRequest().body("Error: " + e.getMessage());
        }
    }
    @PostMapping("/register/parent")
    public ResponseEntity<?> registerParent(
            @RequestBody RegisterParentRequest req) {

        logger.info("Received register parent request for email: {}", req.getEmail());

        try {
            UserDTO result = userService.registerParent(req);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            logger.error("Error registering parent: {}", e.getMessage(), e);
            return ResponseEntity.badRequest().body("Error: " + e.getMessage());
        }
    }



    @PutMapping("/users/{userId}")
    public ResponseEntity<?> updateUser(
            @PathVariable Long userId,
            @RequestBody UpdateUserDTO updateDTO,
            @RequestAttribute(AuthInterceptor.USER_ID) Long adminId) {

        logger.info("Received update request for user: {}", userId);

        try {
            UserDTO result = userService.updateUser(userId, updateDTO, adminId);
            logger.info("User updated successfully: {}", result.getEmail());
            return ResponseEntity.ok(result);

        } catch (Exception e) {
            logger.error("Error updating user: {}", e.getMessage(), e);
            return ResponseEntity.badRequest().body("Error: " + e.getMessage());
        }
    }

}