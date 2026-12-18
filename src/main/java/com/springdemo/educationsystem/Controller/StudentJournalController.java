package com.springdemo.educationsystem.Controller;

import com.springdemo.educationsystem.Service.TeacherJournalService;
import com.springdemo.educationsystem.Security.AuthInterceptor;
import com.springdemo.educationsystem.Security.RequireRole;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/journal/student")
@CrossOrigin("*")
public class StudentJournalController {

    private final TeacherJournalService teacherJournalService;

    public StudentJournalController(TeacherJournalService teacherJournalService) {
        this.teacherJournalService = teacherJournalService;
    }

    @GetMapping("/my")
    @RequireRole(value = "student", message = "Only students can access this journal")
    public ResponseEntity<?> getMyJournal(
            @RequestAttribute(AuthInterceptor.USER_ID) Long userId,
            @RequestParam Integer quarter
    ) {
        return ResponseEntity.ok(teacherJournalService.getStudentJournal(userId, quarter));
    }
}