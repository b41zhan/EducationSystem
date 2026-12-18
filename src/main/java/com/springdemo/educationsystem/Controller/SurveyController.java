package com.springdemo.educationsystem.Controller;

import com.springdemo.educationsystem.DTO.*;
import com.springdemo.educationsystem.Service.SurveyService;
import com.springdemo.educationsystem.Security.AuthInterceptor;
import com.springdemo.educationsystem.Security.RequireRole;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/surveys")
@CrossOrigin("*")
public class SurveyController {

    private final SurveyService surveyService;

    public SurveyController(SurveyService surveyService) {
        this.surveyService = surveyService;
    }

    // ====== ADMIN ======

    @PostMapping
    @RequireRole(value = "admin", message = "Access denied. Admin rights required.")
    public ResponseEntity<?> createSurvey(@RequestBody SurveyCreateDTO dto,
                                          @RequestAttribute(AuthInterceptor.USER_ID) Long adminId) {

        surveyService.createSurvey(dto, adminId);
        return ResponseEntity.ok(Map.of("message", "Survey created"));
    }

    @GetMapping("/admin")
    @RequireRole(value = "admin", message = "Access denied")
    public ResponseEntity<List<SurveyShortDTO>> getAllSurveysAdmin() {
        return ResponseEntity.ok(surveyService.getAllSurveysForAdmin());
    }

    @GetMapping("/{surveyId}/results")
    @RequireRole(value = "admin", message = "Access denied. Admin rights required.")
    public ResponseEntity<?> getSurveyResults(@PathVariable Long surveyId) {
        return ResponseEntity.ok(surveyService.getResults(surveyId));
    }

    // ====== STUDENT / TEACHER ======

    @GetMapping("/available")
    public ResponseEntity<?> getAvailableSurveys(@RequestAttribute(AuthInterceptor.USER_ID) Long userId, @RequestAttribute(AuthInterceptor.ROLE) String role) {


        return ResponseEntity.ok(surveyService.getAvailableSurveys(userId, role));
    }

    @GetMapping("/{surveyId}")
    public ResponseEntity<?> getSurveyDetails(@PathVariable Long surveyId) {
        return ResponseEntity.ok(surveyService.getSurveyDetails(surveyId));
    }

    @PostMapping("/answer")
    public ResponseEntity<?> submitSurvey(@RequestBody SurveyResponseRequest request,
                                          @RequestAttribute(AuthInterceptor.USER_ID) Long userId) {

        surveyService.saveResponse(userId, request);

        return ResponseEntity.ok(Map.of("message", "Ответы сохранены"));
    }

}
