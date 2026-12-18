package com.springdemo.educationsystem.Controller;

import com.springdemo.educationsystem.DTO.LessonDTO;
import com.springdemo.educationsystem.Entity.Lesson;
import com.springdemo.educationsystem.Service.TeacherScheduleService;
import com.springdemo.educationsystem.Service.TeacherService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.springdemo.educationsystem.Security.AuthInterceptor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/teacher/schedule")
@CrossOrigin("*")
public class TeacherScheduleViewController {

    private static final Logger logger = LoggerFactory.getLogger(TeacherScheduleViewController.class);

    private final TeacherScheduleService teacherScheduleService;
    private final TeacherService teacherService;

    public TeacherScheduleViewController(TeacherScheduleService teacherScheduleService,
                                         TeacherService teacherService) {
        this.teacherScheduleService = teacherScheduleService;
        this.teacherService = teacherService;
    }

    // Получить свое расписание на день
    @GetMapping("/my/day")
    public ResponseEntity<?> getMyScheduleForDay(
            @RequestParam(required = false) LocalDate date,
            @RequestAttribute(AuthInterceptor.USER_ID) Long userId) {


        Long teacherId = getCurrentTeacherId(userId);

        try {
            // Если дата не указана, используем сегодняшнюю
            if (date == null) {
                date = LocalDate.now();
            }

            List<Lesson> lessons = teacherScheduleService.getTeacherSchedule(teacherId, date);
            List<LessonDTO> lessonDTOs = lessons.stream()
                    .map(this::convertToDTO)
                    .collect(Collectors.toList());

            return ResponseEntity.ok(lessonDTOs);
        } catch (Exception e) {
            logger.error("Error getting teacher schedule: {}", e.getMessage());
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    // Получить свое расписание на неделю
    @GetMapping("/my/week")
    public ResponseEntity<?> getMyScheduleForWeek(
            @RequestParam(required = false) LocalDate startDate,
            @RequestAttribute(AuthInterceptor.USER_ID) Long userId) {


        Long teacherId = getCurrentTeacherId(userId);

        try {
            // Если начальная дата не указана, используем начало текущей недели
            if (startDate == null) {
                startDate = LocalDate.now().with(java.time.DayOfWeek.MONDAY);
            }
            LocalDate endDate = startDate.plusDays(6);

            List<Lesson> lessons = teacherScheduleService.getTeacherScheduleForWeek(teacherId, startDate, endDate);
            List<LessonDTO> lessonDTOs = lessons.stream()
                    .map(this::convertToDTO)
                    .collect(Collectors.toList());

            return ResponseEntity.ok(lessonDTOs);
        } catch (Exception e) {
            logger.error("Error getting teacher week schedule: {}", e.getMessage());
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    private Long getCurrentTeacherId(Long userId) {
        // Получаем teacherId по userId
        var teacher = teacherService.getTeacherByUserId(userId);
        if (teacher == null) {
            throw new RuntimeException("Teacher not found for user id: " + userId);
        }
        return teacher.getId();
    }


    private LessonDTO convertToDTO(Lesson lesson) {
        LessonDTO dto = new LessonDTO();
        dto.setId(lesson.getId());
        dto.setDayId(lesson.getDay().getId());
        dto.setLessonNumber(lesson.getLessonNumber());
        dto.setStartTime(lesson.getStartTime());
        dto.setEndTime(lesson.getEndTime());
        dto.setSubjectId(lesson.getSubject().getId());
        dto.setSubjectName(lesson.getSubject().getName());
        dto.setClassroom(lesson.getClassroom());

        if (lesson.getTeacher() != null) {
            dto.setTeacherId(lesson.getTeacher().getId());
            if (lesson.getTeacher().getUser() != null) {
                dto.setTeacherName(lesson.getTeacher().getUser().getFirstName() + " " +
                        lesson.getTeacher().getUser().getLastName());
            }
        }

        // Добавляем информацию о классе
        if (lesson.getDay() != null && lesson.getDay().getTemplate() != null) {
            var schoolClass = lesson.getDay().getTemplate().getSchoolClass();
            if (schoolClass != null) {
                dto.setClassName(schoolClass.getName());
            }
        }

        // ДОБАВЛЯЕМ ДЕНЬ НЕДЕЛИ И ДАТУ
        if (lesson.getDay() != null) {
            dto.setDayOfWeek(lesson.getDay().getDayOfWeek().name());
            dto.setDate(lesson.getDay().getDate());
        }

        return dto;
    }
}