package com.springdemo.educationsystem.Controller;

import com.springdemo.educationsystem.DTO.TagDTO;
import com.springdemo.educationsystem.Security.AuthInterceptor;
import com.springdemo.educationsystem.Security.RequireRole;
import com.springdemo.educationsystem.Service.TagService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Аутентификация — в AuthInterceptor, роль — через @RequireRole.
 * userId берётся из атрибута запроса, который заполнил интерцептор по JWT.
 */
@RestController
@RequestMapping("/api/tags")
@CrossOrigin("*")
public class TagController {

    private static final Logger logger = LoggerFactory.getLogger(TagController.class);

    private final TagService tagService;

    public TagController(TagService tagService) {
        this.tagService = tagService;
    }

    @GetMapping
    public ResponseEntity<?> getAllTags() {
        try {
            List<TagDTO> tags = tagService.getAllTags();
            return ResponseEntity.ok(tags);
        } catch (Exception e) {
            logger.error("Error getting tags: {}", e.getMessage());
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/student/my")
    @RequireRole(value = "student", message = "Only students can access tags")
    public ResponseEntity<?> getMyTags(@RequestAttribute(AuthInterceptor.USER_ID) Long studentId) {
        try {
            List<TagDTO> tags = tagService.getStudentTags(studentId);
            return ResponseEntity.ok(tags);
        } catch (Exception e) {
            logger.error("Error getting student tags: {}", e.getMessage());
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/student/available")
    @RequireRole(value = "student", message = "Only students can access tags")
    public ResponseEntity<?> getAvailableTags(@RequestAttribute(AuthInterceptor.USER_ID) Long studentId) {
        try {
            List<TagDTO> tags = tagService.getAvailableTagsForStudent(studentId);
            return ResponseEntity.ok(tags);
        } catch (Exception e) {
            logger.error("Error getting available tags: {}", e.getMessage());
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PutMapping("/student/update")
    @RequireRole(value = "student", message = "Only students can update tags")
    public ResponseEntity<?> updateStudentTags(
            @RequestBody Map<String, List<Long>> request,
            @RequestAttribute(AuthInterceptor.USER_ID) Long studentId) {

        List<Long> tagIds = request.get("tagIds");

        try {
            tagService.updateStudentTags(studentId, tagIds);
            logger.info("Student {} updated tags: {}", studentId, tagIds);
            return ResponseEntity.ok(Map.of("message", "Теги успешно обновлены"));
        } catch (Exception e) {
            logger.error("Error updating student tags: {}", e.getMessage());
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
}
