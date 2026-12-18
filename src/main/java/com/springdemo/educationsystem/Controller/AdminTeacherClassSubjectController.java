package com.springdemo.educationsystem.Controller;

import com.springdemo.educationsystem.DTO.AdminTeacherClassSubjectCreateDTO;
import com.springdemo.educationsystem.Entity.Role;
import com.springdemo.educationsystem.Entity.User;
import com.springdemo.educationsystem.Repository.UserRepository;
import com.springdemo.educationsystem.Service.TeacherClassSubjectService;
import com.springdemo.educationsystem.Security.RequireRole;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/admin/teaching-assignments")
@CrossOrigin("*")
@RequireRole(value = "admin", message = "Access denied. Admin rights required.")
public class AdminTeacherClassSubjectController {

    private final TeacherClassSubjectService teacherClassSubjectService;
    private final UserRepository userRepository;

    public AdminTeacherClassSubjectController(TeacherClassSubjectService teacherClassSubjectService,
                                              UserRepository userRepository) {
        this.teacherClassSubjectService = teacherClassSubjectService;
        this.userRepository = userRepository;
    }

    @GetMapping("/school/{schoolId}")
    public ResponseEntity<?> getBySchool(@PathVariable Long schoolId) {

        try {
            return ResponseEntity.ok(teacherClassSubjectService.getAssignmentsBySchool(schoolId));
        } catch (Exception e) {
            return badRequest(e);
        }
    }

    @GetMapping("/school/{schoolId}/teachers")
    public ResponseEntity<?> getTeachersBySchool(@PathVariable Long schoolId) {

        try {
            return ResponseEntity.ok(teacherClassSubjectService.getTeachersBySchool(schoolId));
        } catch (Exception e) {
            return badRequest(e);
        }
    }

    @PostMapping
    public ResponseEntity<?> create(@RequestBody AdminTeacherClassSubjectCreateDTO dto) {

        try {
            return ResponseEntity.ok(teacherClassSubjectService.createAssignment(dto));
        } catch (Exception e) {
            return badRequest(e);
        }
    }

    @DeleteMapping("/{assignmentId}")
    public ResponseEntity<?> deactivate(@PathVariable Long assignmentId) {

        try {
            teacherClassSubjectService.deactivateAssignment(assignmentId);
            return ResponseEntity.ok(Map.of("message", "Teaching assignment deactivated"));
        } catch (Exception e) {
            return badRequest(e);
        }
    }




    private ResponseEntity<Map<String, String>> badRequest(Exception e) {
        return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
    }
}