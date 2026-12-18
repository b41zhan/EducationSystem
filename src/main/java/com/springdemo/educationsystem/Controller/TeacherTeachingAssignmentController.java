package com.springdemo.educationsystem.Controller;

import com.springdemo.educationsystem.Service.TeacherClassSubjectService;
import com.springdemo.educationsystem.Security.AuthInterceptor;
import com.springdemo.educationsystem.Security.RequireRole;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/teacher/teaching-assignments")
@CrossOrigin("*")
@RequireRole(value = "teacher", message = "Only teachers can access teaching assignments")
public class TeacherTeachingAssignmentController {

    private final TeacherClassSubjectService teacherClassSubjectService;

    public TeacherTeachingAssignmentController(TeacherClassSubjectService teacherClassSubjectService) {
        this.teacherClassSubjectService = teacherClassSubjectService;
    }

    @GetMapping("/pairs")
    public ResponseEntity<?> getMyPairs(@RequestAttribute(AuthInterceptor.USER_ID) Long userId) {
        return ResponseEntity.ok(teacherClassSubjectService.getTeacherPairs(userId));
    }

    @GetMapping("/classes")
    public ResponseEntity<?> getMyClasses(@RequestAttribute(AuthInterceptor.USER_ID) Long userId) {
        return ResponseEntity.ok(teacherClassSubjectService.getTeacherClasses(userId));
    }

    @GetMapping("/subjects")
    public ResponseEntity<?> getMySubjects(@RequestAttribute(AuthInterceptor.USER_ID) Long userId) {
        return ResponseEntity.ok(teacherClassSubjectService.getTeacherSubjects(userId));
    }


}