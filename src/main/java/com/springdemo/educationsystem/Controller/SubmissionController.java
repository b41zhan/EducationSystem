package com.springdemo.educationsystem.Controller;

import com.springdemo.educationsystem.DTO.SubmissionDTO;
import com.springdemo.educationsystem.DTO.GradeDTO;
import com.springdemo.educationsystem.Service.SubmissionService;
import com.springdemo.educationsystem.Security.AuthInterceptor;
import com.springdemo.educationsystem.Security.RequireRole;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/submissions")
@CrossOrigin("*")
public class SubmissionController {

    private final SubmissionService submissionService;
    public SubmissionController(SubmissionService submissionService) {
        this.submissionService = submissionService;
    }

    @PostMapping
    @RequireRole(value = "student", message = "Only students can submit assignments")
    public ResponseEntity<?> createSubmission(
            @RequestBody Map<String, Object> submissionData,
            @RequestAttribute(AuthInterceptor.USER_ID) Long studentId) {

        try {
            Long assignmentId = Long.valueOf(submissionData.get("assignmentId").toString());
            String filePath = (String) submissionData.get("filePath");
            String fileName = (String) submissionData.get("fileName");
            Long fileSize = Long.valueOf(submissionData.get("fileSize").toString());

            String comment = "";
            if (submissionData.containsKey("comment")) {
                comment = (String) submissionData.get("comment");
            }

            submissionService.createSubmission(assignmentId, studentId, filePath, fileName, fileSize, comment);

            return ResponseEntity.ok(Map.of("message", "Assignment submitted successfully"));

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }


    @PostMapping("/grade")
    @RequireRole(value = "teacher", message = "Only teachers can grade assignments")
    public ResponseEntity<?> gradeSubmission(
            @RequestBody GradeDTO gradeDTO,
            @RequestAttribute(AuthInterceptor.USER_ID) Long teacherId) {

        try {
            submissionService.gradeSubmission(gradeDTO, teacherId);
            return ResponseEntity.ok(Map.of("message", "Assignment graded successfully"));

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/my")
    public ResponseEntity<?> getMySubmissions(@RequestAttribute(AuthInterceptor.USER_ID) Long userId,
                                              @RequestAttribute(AuthInterceptor.ROLE) String userRole) {

        try {
            List<SubmissionDTO> submissions;
            if ("student".equals(userRole)) {
                submissions = submissionService.getSubmissionsByStudent(userId);
            } else if ("teacher".equals(userRole)) {
                submissions = submissionService.getSubmissionsForTeacher(userId);
            } else {
                return ResponseEntity.status(403).body(Map.of("error", "Access denied"));
            }

            return ResponseEntity.ok(submissions);

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/assignment/{assignmentId}")
    public ResponseEntity<?> getSubmissionsByAssignment(
            @PathVariable Long assignmentId) {

        try {
            List<SubmissionDTO> submissions = submissionService.getSubmissionsByAssignment(assignmentId);
            return ResponseEntity.ok(submissions);

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

}