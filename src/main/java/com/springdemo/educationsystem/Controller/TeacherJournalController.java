package com.springdemo.educationsystem.Controller;

import com.springdemo.educationsystem.DTO.*;
import com.springdemo.educationsystem.Service.TeacherClassSubjectService;
import com.springdemo.educationsystem.Service.TeacherJournalService;
import com.springdemo.educationsystem.Security.AuthInterceptor;
import com.springdemo.educationsystem.Security.RequireRole;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/journal/teacher")
@CrossOrigin("*")
@RequireRole(value = "teacher", message = "Only teachers can access journal")
public class TeacherJournalController {

    private final TeacherJournalService teacherJournalService;
    private final TeacherClassSubjectService teacherClassSubjectService;

    public TeacherJournalController(TeacherJournalService teacherJournalService,
                                    TeacherClassSubjectService teacherClassSubjectService) {
        this.teacherJournalService = teacherJournalService;
        this.teacherClassSubjectService = teacherClassSubjectService;
    }

    @GetMapping("/my-classes-subjects")
    public ResponseEntity<?> getMyClassesSubjects(@RequestAttribute(AuthInterceptor.USER_ID) Long userId) {
        return ResponseEntity.ok(teacherClassSubjectService.getTeacherPairs(userId));
    }

    @GetMapping
    public ResponseEntity<?> getJournal(@RequestAttribute(AuthInterceptor.USER_ID) Long userId,
                                        @RequestParam Long classId,
                                        @RequestParam Long subjectId,
                                        @RequestParam Integer quarter) {
        teacherClassSubjectService.requireTeacherHasClassSubject(userId, classId, subjectId);
        return ResponseEntity.ok(teacherJournalService.getJournal(userId, classId, subjectId, quarter));
    }

    @PutMapping("/attendance")
    public ResponseEntity<?> toggleAttendance(@RequestAttribute(AuthInterceptor.USER_ID) Long userId,
                                              @RequestBody UpsertAttendanceDTO request) {
        teacherClassSubjectService.requireTeacherHasClassSubject(
                userId, request.getClassId(), request.getSubjectId()
        );
        teacherJournalService.toggleAttendance(userId, request);
        return ResponseEntity.ok(Map.of("message", "Attendance toggled"));
    }

    @PutMapping("/lesson-grade")
    public ResponseEntity<?> upsertLessonGrade(@RequestAttribute(AuthInterceptor.USER_ID) Long userId,
                                               @RequestBody UpsertLessonGradeDTO request) {
        teacherClassSubjectService.requireTeacherHasClassSubject(
                userId, request.getClassId(), request.getSubjectId()
        );
        teacherJournalService.upsertLessonGrade(userId, request);
        return ResponseEntity.ok(Map.of("message", "Lesson grade saved"));
    }

    @PutMapping("/quarter-final")
    public ResponseEntity<?> upsertQuarterFinal(@RequestAttribute(AuthInterceptor.USER_ID) Long userId,
                                                @RequestBody UpsertFinalGradeDTO request) {
        teacherClassSubjectService.requireTeacherHasClassSubject(
                userId, request.getClassId(), request.getSubjectId()
        );
        teacherJournalService.upsertQuarterFinalGrade(userId, request);
        return ResponseEntity.ok(Map.of("message", "Quarter final saved"));
    }

    @PutMapping("/year-final")
    public ResponseEntity<?> upsertYearFinal(@RequestAttribute(AuthInterceptor.USER_ID) Long userId,
                                             @RequestBody UpsertFinalGradeDTO request) {
        teacherClassSubjectService.requireTeacherHasClassSubject(
                userId, request.getClassId(), request.getSubjectId()
        );
        teacherJournalService.upsertYearFinalGrade(userId, request);
        return ResponseEntity.ok(Map.of("message", "Year final saved"));
    }

    @PostMapping("/calculate-quarter-final")
    public ResponseEntity<?> calculateQuarterFinal(@RequestAttribute(AuthInterceptor.USER_ID) Long userId,
                                                   @RequestParam Long classId,
                                                   @RequestParam Long subjectId,
                                                   @RequestParam Long studentId,
                                                   @RequestParam Integer quarter) {
        teacherClassSubjectService.requireTeacherHasClassSubject(userId, classId, subjectId);
        return ResponseEntity.ok(
                teacherJournalService.calculateQuarterFinal(userId, classId, subjectId, studentId, quarter)
        );
    }

    @PostMapping("/calculate-year-final")
    public ResponseEntity<?> calculateYearFinal(@RequestAttribute(AuthInterceptor.USER_ID) Long userId,
                                                @RequestParam Long classId,
                                                @RequestParam Long subjectId,
                                                @RequestParam Long studentId) {
        teacherClassSubjectService.requireTeacherHasClassSubject(userId, classId, subjectId);
        return ResponseEntity.ok(
                teacherJournalService.calculateYearFinal(userId, classId, subjectId, studentId)
        );
    }

    @PostMapping("/sync-assignments")
    public ResponseEntity<?> syncAssignments(@RequestAttribute(AuthInterceptor.USER_ID) Long userId,
                                             @RequestParam Long classId,
                                             @RequestParam Long subjectId,
                                             @RequestParam Integer quarter) {
        teacherClassSubjectService.requireTeacherHasClassSubject(userId, classId, subjectId);
        teacherJournalService.syncAssignments(userId, classId, subjectId, quarter);
        return ResponseEntity.ok(Map.of("message", "Assignments synced"));
    }

    @PostMapping("/sync-quizzes")
    public ResponseEntity<?> syncQuizzes(@RequestAttribute(AuthInterceptor.USER_ID) Long userId,
                                         @RequestParam Long classId,
                                         @RequestParam Long subjectId,
                                         @RequestParam Integer quarter) {
        teacherClassSubjectService.requireTeacherHasClassSubject(userId, classId, subjectId);
        teacherJournalService.syncQuizzes(userId, classId, subjectId, quarter);
        return ResponseEntity.ok(Map.of("message", "Quizzes synced"));
    }

}