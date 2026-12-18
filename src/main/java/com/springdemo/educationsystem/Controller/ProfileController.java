package com.springdemo.educationsystem.Controller;

import com.springdemo.educationsystem.Entity.User;
import com.springdemo.educationsystem.Service.UserService;
import com.springdemo.educationsystem.Security.AuthInterceptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;
import java.util.HashMap;

@RestController
@RequestMapping("/api/profile")
public class ProfileController {
    private final UserService userService;
    public ProfileController(UserService userService) {
        this.userService = userService;
    }

    // Получить данные профиля
    @GetMapping
    public ResponseEntity<?> getProfile(@RequestAttribute(AuthInterceptor.USER_ID) Long userId) {
        try {

            User user = userService.findById(userId);

            if (user == null) {
                return ResponseEntity.status(404).body(Map.of("error", "User not found"));
            }

            Map<String, Object> profileData = new HashMap<>();
            profileData.put("firstName", user.getFirstName());
            profileData.put("lastName", user.getLastName());
            profileData.put("email", user.getEmail());
            profileData.put("profilePhotoPath", user.getProfilePhotoPath());
            profileData.put("bio", user.getBio());

            // ДОБАВЛЕНО: полный URL для фронтенда
            if (user.getProfilePhotoPath() != null && !user.getProfilePhotoPath().isEmpty()) {
                String fullImageUrl = "/uploads/" + user.getProfilePhotoPath();
                profileData.put("profilePhotoUrl", fullImageUrl);
            } else {
                profileData.put("profilePhotoUrl", null);
            }

            return ResponseEntity.ok(profileData);

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    // Обновить "кратко о себе"
    @PutMapping("/bio")
    public ResponseEntity<?> updateBio(@RequestBody Map<String, String> request,
                                       @RequestAttribute(AuthInterceptor.USER_ID) Long userId) {
        try {

            String bio = request.get("bio");

            userService.updateUserBio(userId, bio);

            return ResponseEntity.ok(Map.of("message", "Bio updated successfully"));

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    // Загрузить аватарку
    @PostMapping("/avatar")
    public ResponseEntity<?> uploadAvatar(@RequestParam("file") MultipartFile file,
                                          @RequestAttribute(AuthInterceptor.USER_ID) Long userId) {
        try {


            String filePath = userService.saveProfilePhoto(userId, file);

            return ResponseEntity.ok(Map.of(
                    "message", "Avatar uploaded successfully",
                    "filePath", filePath,
                    "profilePhotoUrl", "/uploads/" + filePath // ДОБАВЛЕНО
            ));

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    // Удалить аватарку
    @DeleteMapping("/avatar")
    public ResponseEntity<?> deleteAvatar(@RequestAttribute(AuthInterceptor.USER_ID) Long userId) {
        try {

            userService.deleteProfilePhoto(userId);

            return ResponseEntity.ok(Map.of("message", "Avatar deleted successfully"));

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

}
