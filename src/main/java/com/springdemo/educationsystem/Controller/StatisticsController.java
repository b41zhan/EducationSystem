package com.springdemo.educationsystem.Controller;

import com.springdemo.educationsystem.DTO.ClassStatsDTO;
import com.springdemo.educationsystem.Entity.SchoolClass;
import com.springdemo.educationsystem.Service.StatisticsService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.springdemo.educationsystem.Security.AuthInterceptor;
import com.springdemo.educationsystem.Security.RequireRole;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/statistics")
@CrossOrigin("*")
public class StatisticsController {

    private static final Logger logger = LoggerFactory.getLogger(StatisticsController.class);

    private final StatisticsService statisticsService;

    public StatisticsController(StatisticsService statisticsService) {
        this.statisticsService = statisticsService;
    }

    @GetMapping("/teacher/classes")
    @RequireRole(value = "teacher", message = "Only teachers can access statistics")
    public ResponseEntity<?> getTeacherClasses(
            @RequestAttribute(AuthInterceptor.USER_ID) Long teacherId) {




        try {
            List<SchoolClass> classes = statisticsService.getTeacherClasses(teacherId);
            logger.info("Retrieved {} classes for teacher {}", classes.size(), teacherId);
            return ResponseEntity.ok(classes);
        } catch (Exception e) {
            logger.error("Error getting teacher classes: {}", e.getMessage());
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/class/{classId}")
    @RequireRole(value = "teacher", message = "Only teachers can access statistics")
    public ResponseEntity<?> getClassStatistics(
            @PathVariable Long classId,
            @RequestAttribute(AuthInterceptor.USER_ID) Long teacherId) {




        try {
            ClassStatsDTO classStats = statisticsService.getClassStatistics(teacherId, classId);
            logger.info("Retrieved statistics for class {} by teacher {}", classId, teacherId);
            return ResponseEntity.ok(classStats);
        } catch (Exception e) {
            logger.error("Error getting class statistics: {}", e.getMessage());
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/teacher/summary")
    @RequireRole(value = "teacher", message = "Only teachers can access statistics")
    public ResponseEntity<?> getTeacherStatisticsSummary(
            @RequestAttribute(AuthInterceptor.USER_ID) Long teacherId) {




        try {
            List<ClassStatsDTO> classesStats = statisticsService.getTeacherClassesStatistics(teacherId);
            logger.info("Retrieved summary statistics for teacher {}", teacherId);
            return ResponseEntity.ok(classesStats);
        } catch (Exception e) {
            logger.error("Error getting teacher statistics summary: {}", e.getMessage());
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

}
