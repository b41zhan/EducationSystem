package com.springdemo.educationsystem.Controller;

import com.springdemo.educationsystem.Entity.Parent;
import com.springdemo.educationsystem.Entity.ParentStudent;
import com.springdemo.educationsystem.Entity.Student;
import com.springdemo.educationsystem.Repository.GradeRepository;
import com.springdemo.educationsystem.Repository.ParentRepository;
import com.springdemo.educationsystem.Repository.ParentStudentRepository;
import com.springdemo.educationsystem.Repository.StudentRepository;
import com.springdemo.educationsystem.Service.LessonService;
import com.springdemo.educationsystem.Security.AuthInterceptor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/parent")
@CrossOrigin("*")
public class ParentController {

    private final ParentStudentRepository parentStudentRepository;
    private final StudentRepository studentRepository;
    private final ParentRepository parentRepository;
    private final GradeRepository gradeRepository;
    private final LessonService lessonService;

    public ParentController(
            ParentStudentRepository parentStudentRepository,
            StudentRepository studentRepository,
            GradeRepository gradeRepository,
            ParentRepository parentRepository,
            LessonService lessonService
    ) {
        this.parentStudentRepository = parentStudentRepository;
        this.studentRepository = studentRepository;
        this.gradeRepository = gradeRepository;
        this.parentRepository = parentRepository;
        this.lessonService = lessonService;
    }



    private Parent getAuthorizedParent(Long parentUserId) {
        return parentRepository.findById(parentUserId)
                .orElseThrow(() -> new RuntimeException("Parent not found"));
    }

    private Student getLinkedStudentOrThrow(Parent parent, Long studentId) {
        boolean linked = parentStudentRepository.existsByParentIdAndStudentId(parent.getId(), studentId);

        if (!linked) {
            throw new RuntimeException("This child is not linked to this parent");
        }

        return studentRepository.findById(studentId)
                .orElseThrow(() -> new RuntimeException("Student not found"));
    }

    @GetMapping("/children")
    public ResponseEntity<?> getMyChildren(@RequestAttribute(AuthInterceptor.USER_ID) Long parentUserId) {
        try {
            Parent parent = getAuthorizedParent(parentUserId);

            List<ParentStudent> links = parentStudentRepository.findByParentId(parent.getId());
            if (links == null || links.isEmpty()) {
                return ResponseEntity.ok(List.of());
            }

            List<Map<String, Object>> children = links.stream()
                    .map(ParentStudent::getStudent)
                    .filter(Objects::nonNull)
                    .map(this::toChildCardMap)
                    .collect(Collectors.toList());

            return ResponseEntity.ok(children);

        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    private Map<String, Object> toChildCardMap(Student s) {
        String fio = "";
        String className = null;
        String schoolName = null;

        if (s.getUser() != null) {
            fio = String.format("%s %s%s",
                    safe(s.getUser().getLastName()),
                    safe(s.getUser().getFirstName()),
                    s.getUser().getPatronymic() != null ? " " + s.getUser().getPatronymic() : ""
            ).trim();
        }

        if (s.getSchoolClass() != null) {
            className = s.getSchoolClass().getName();
            if (s.getSchoolClass().getSchool() != null) {
                schoolName = s.getSchoolClass().getSchool().getName();
            }
        }

        Map<String, Object> result = new HashMap<>();
        result.put("id", s.getId());
        result.put("fio", fio);
        result.put("className", className);
        result.put("schoolName", schoolName);
        return result;
    }

    private String safe(String x) {
        return x == null ? "" : x;
    }

    @GetMapping("/children/{studentId}/grades")
    public ResponseEntity<?> getChildGrades(
            @RequestAttribute(AuthInterceptor.USER_ID) Long parentUserId,
            @PathVariable Long studentId,
            @RequestParam(defaultValue = "20") int limit
    ) {
        try {
            Parent parent = getAuthorizedParent(parentUserId);
            getLinkedStudentOrThrow(parent, studentId);

            var grades = gradeRepository.findByStudentId(studentId);

            grades.sort((a, b) -> {
                if (a.getGradedAt() == null && b.getGradedAt() == null) return 0;
                if (a.getGradedAt() == null) return 1;
                if (b.getGradedAt() == null) return -1;
                return b.getGradedAt().compareTo(a.getGradedAt());
            });

            List<Map<String, Object>> rows = grades.stream()
                    .limit(Math.max(1, limit))
                    .map(g -> {
                        Map<String, Object> row = new HashMap<>();
                        row.put("date", g.getGradedAt());
                        row.put("subject",
                                g.getSubmission() != null
                                        && g.getSubmission().getAssignment() != null
                                        && g.getSubmission().getAssignment().getSubject() != null
                                        ? g.getSubmission().getAssignment().getSubject().getName()
                                        : null
                        );
                        row.put("grade", g.getGradeValue());
                        return row;
                    })
                    .collect(Collectors.toList());

            return ResponseEntity.ok(rows);

        } catch (RuntimeException e) {
            if ("This child is not linked to this parent".equals(e.getMessage())) {
                return ResponseEntity.status(403).body(Map.of("error", e.getMessage()));
            }
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/notifications")
    public ResponseEntity<?> getNotifications() {
        return ResponseEntity.ok(List.of(
                Map.of(
                        "title", "Тестовое уведомление",
                        "text", "Это тест",
                        "date", LocalDateTime.now()
                )
        ));
    }

    @GetMapping("/children/{studentId}/schedule")
    public ResponseEntity<?> getChildSchedule(
            @PathVariable Long studentId,
            @RequestParam(required = false) String date,
            @RequestParam(required = false) String weekStart,
            @RequestAttribute(AuthInterceptor.USER_ID) Long parentUserId
    ) {
        try {
            Parent parent = getAuthorizedParent(parentUserId);
            Student student = getLinkedStudentOrThrow(parent, studentId);

            if (student.getSchoolClass() == null) {
                return ResponseEntity.badRequest().body(Map.of("error", "Student class not found"));
            }

            if (date != null && !date.isBlank()) {
                LocalDate d = LocalDate.parse(date);
                return ResponseEntity.ok(
                        lessonService.getLessonsByClassAndDate(student.getSchoolClass(), d)
                );
            }

            if (weekStart != null && !weekStart.isBlank()) {
                LocalDate monday = LocalDate.parse(weekStart);
                Map<String, Object> result = new LinkedHashMap<>();

                for (int i = 0; i < 7; i++) {
                    LocalDate current = monday.plusDays(i);
                    result.put(
                            current.toString(),
                            lessonService.getLessonsByClassAndDate(student.getSchoolClass(), current)
                    );
                }

                return ResponseEntity.ok(result);
            }

            LocalDate today = LocalDate.now();
            return ResponseEntity.ok(
                    lessonService.getLessonsByClassAndDate(student.getSchoolClass(), today)
            );

        } catch (RuntimeException e) {
            if ("This child is not linked to this parent".equals(e.getMessage())) {
                return ResponseEntity.status(403).body(Map.of("error", e.getMessage()));
            }
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
}