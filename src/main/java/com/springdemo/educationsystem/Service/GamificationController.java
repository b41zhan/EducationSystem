package com.springdemo.educationsystem.Controller;

import com.springdemo.educationsystem.DTO.AchievementDTO;
import com.springdemo.educationsystem.DTO.LeaderboardDTO;
import com.springdemo.educationsystem.DTO.StudentGamificationStatsDTO;
import com.springdemo.educationsystem.DTO.XpHistoryDTO;
import com.springdemo.educationsystem.DTO.AchievementsStatsDTO;
import com.springdemo.educationsystem.Service.GamificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.springdemo.educationsystem.Security.AuthInterceptor;
import com.springdemo.educationsystem.Security.RequireRole;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/gamification")
@CrossOrigin("*")
public class GamificationController {

    private static final Logger logger = LoggerFactory.getLogger(GamificationController.class);

    private final GamificationService gamificationService;

    public GamificationController(GamificationService gamificationService) {
        this.gamificationService = gamificationService;
    }
    // --------------------------------------------------
    // ВСПОМОГАТЕЛЬНЫЙ МЕТОД
    // --------------------------------------------------
    // --------------------------------------------------
    // СТАТИСТИКА СТУДЕНТА (ОСНОВНАЯ КАРТОЧКА)
    // --------------------------------------------------
    @GetMapping("/student/stats")
    @RequireRole(value = "student", message = "Access denied. Students only.")
    public ResponseEntity<?> getStudentStats(
            @RequestAttribute(AuthInterceptor.USER_ID) Long studentId) {




        try {
            StudentGamificationStatsDTO stats = gamificationService.getStudentGamificationStats(studentId);
            return ResponseEntity.ok(stats);
        } catch (Exception e) {
            logger.error("Error getting student gamification stats: {}", e.getMessage());
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    // --------------------------------------------------
    // СТАТИСТИКА КОНКРЕТНОГО СТУДЕНТА ДЛЯ УЧИТЕЛЯ
    // --------------------------------------------------
    @GetMapping("/teacher/student/{studentId}/stats")
    @RequireRole(value = "teacher", message = "Access denied. Teachers only.")
    public ResponseEntity<?> getStudentStatsForTeacher(
            @PathVariable Long studentId) {




        try {
            // ВАЖНО: используем НОВЫЙ DTO
            var stats = gamificationService.getTeacherStudentDetails(studentId);
            return ResponseEntity.ok(stats);

        } catch (Exception e) {
            logger.error("Error getting student gamification details for teacher: {}", e.getMessage());
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }


    // --------------------------------------------------
    // ЛИДЕРБОРД
    // --------------------------------------------------

    @GetMapping("/leaderboard")
    public ResponseEntity<?> getLeaderboard(
            @RequestParam(required = false) Long classId) {


        try {
            List<LeaderboardDTO> leaderboard = gamificationService.getLeaderboard(classId);
            return ResponseEntity.ok(leaderboard);
        } catch (Exception e) {
            logger.error("Error getting leaderboard: {}", e.getMessage());
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    // --------------------------------------------------
    // СПИСОК ДОСТИЖЕНИЙ СТУДЕНТА
    // --------------------------------------------------

    @GetMapping("/student/achievements")
    @RequireRole(value = "student", message = "Access denied. Students only.")
    public ResponseEntity<?> getStudentAchievements(
            @RequestAttribute(AuthInterceptor.USER_ID) Long studentId) {




        try {
            List<AchievementDTO> achievements = gamificationService.getStudentAchievements(studentId);
            return ResponseEntity.ok(achievements);
        } catch (Exception e) {
            logger.error("Error getting student achievements: {}", e.getMessage());
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    // --------------------------------------------------
    // ИНИЦИАЛИЗАЦИЯ НАБОРА ДОСТИЖЕНИЙ (АДМИН)
    // --------------------------------------------------
    @PostMapping("/admin/initialize-achievements")
    @RequireRole(value = "admin", message = "Access denied. Admin only.")
    public ResponseEntity<?> initializeAchievements() {
        try {
            gamificationService.initializeDefaultAchievements();
            return ResponseEntity.ok(Map.of("message", "Default achievements initialized successfully"));
        } catch (Exception e) {
            logger.error("Error initializing achievements: {}", e.getMessage());
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    // --------------------------------------------------
    // НОВОЕ: ИСТОРИЯ XP ДЛЯ ГРАФИКА
    // --------------------------------------------------
    @GetMapping("/student/xp-history")
    @RequireRole(value = "student", message = "Access denied. Students only.")
    public ResponseEntity<?> getStudentXpHistory(
            @RequestAttribute(AuthInterceptor.USER_ID) Long studentId) {




        try {
            List<XpHistoryDTO> history = gamificationService.getXpHistory(studentId);
            return ResponseEntity.ok(history);
        } catch (Exception e) {
            logger.error("Error getting XP history: {}", e.getMessage());
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    // --------------------------------------------------
    // НОВОЕ: СТАТИСТИКА ДОСТИЖЕНИЙ ДЛЯ ДИАГРАММ
    // --------------------------------------------------
    @GetMapping("/student/achievement-stats")
    @RequireRole(value = "student", message = "Access denied. Students only.")
    public ResponseEntity<?> getStudentAchievementStats(
            @RequestAttribute(AuthInterceptor.USER_ID) Long studentId) {




        try {
            AchievementsStatsDTO stats = gamificationService.getAchievementStats(studentId);
            return ResponseEntity.ok(stats);
        } catch (Exception e) {
            logger.error("Error getting achievement stats: {}", e.getMessage());
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
}
