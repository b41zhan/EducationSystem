package com.springdemo.educationsystem.Controller;

import com.springdemo.educationsystem.DTO.AssignmentDTO;
import com.springdemo.educationsystem.DTO.CreateAssignmentDTO;
import com.springdemo.educationsystem.Entity.Assignment;
import com.springdemo.educationsystem.Entity.Student;
import com.springdemo.educationsystem.Entity.User;
import com.springdemo.educationsystem.Repository.StudentRepository;
import com.springdemo.educationsystem.Service.AssignmentService;
import com.springdemo.educationsystem.Service.NotificationService;
import com.springdemo.educationsystem.Service.TeacherService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.springdemo.educationsystem.Security.AuthInterceptor;
import com.springdemo.educationsystem.Security.RequireRole;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/teacher/assignments")
@CrossOrigin("*")
@RequireRole(value = "teacher", message = "Access denied")
public class TeacherAssignmentController {

    private static final Logger logger = LoggerFactory.getLogger(TeacherAssignmentController.class);

    private final AssignmentService assignmentService;
    private final TeacherService teacherService;
    private final NotificationService notificationService;
    private final StudentRepository studentRepository;
    public TeacherAssignmentController(AssignmentService assignmentService,TeacherService teacherService, NotificationService notificationService, StudentRepository studentRepository) {
        this.assignmentService = assignmentService;
        this.teacherService = teacherService;
        this.notificationService = notificationService;
        this.studentRepository = studentRepository;
    }


    @PostMapping
    @RequireRole(value = "teacher", message = "Only teachers can create assignments")
    public ResponseEntity<?> createAssignment(
            @RequestBody CreateAssignmentDTO createDTO,
            @RequestAttribute(AuthInterceptor.USER_ID) Long teacherId) {

        logger.info("Creating assignment: {}", createDTO.getTitle());



        try {
            Assignment createdAssignment = assignmentService.createAssignmentWithDTO(createDTO, teacherId);
            AssignmentDTO assignmentDTO = assignmentService.convertToDTO(createdAssignment);

            createNotificationsForNewAssignment(createdAssignment);

            return ResponseEntity.ok(assignmentDTO);
        } catch (Exception e) {
            logger.error("Error creating assignment: {}", e.getMessage());
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    private void createNotificationsForNewAssignment(Assignment assignment) {
        try {
            List<Student> students = studentRepository.findBySchoolClassId(assignment.getSchoolClass().getId());

            for (Student student : students) {
                User studentUser = student.getUser();
                notificationService.createNewAssignmentNotification(
                        studentUser,
                        assignment.getTitle(),
                        assignment.getId()
                );
            }

            logger.info("Created notifications for {} students", students.size());
        } catch (Exception e) {
            logger.error("Error creating notifications: {}", e.getMessage());
        }
    }


    @GetMapping("/my")
    public ResponseEntity<?> getMyAssignments(
            @RequestAttribute(AuthInterceptor.USER_ID) Long teacherId) {


        List<AssignmentDTO> assignments = assignmentService.getAssignmentsByTeacher(teacherId);

        return ResponseEntity.ok(assignments);
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateAssignment(
            @PathVariable Long id,
            @RequestBody Assignment assignmentDetails,
            @RequestAttribute(AuthInterceptor.USER_ID) Long teacherId) {


        if (!isAssignmentOwner(id, teacherId)) {
            return ResponseEntity.status(403).body(Map.of("error", "You can only edit your own assignments"));
        }

        Assignment updatedAssignment = assignmentService.updateAssignment(id, assignmentDetails);
        if (updatedAssignment != null) {
            AssignmentDTO assignmentDTO = assignmentService.convertToDTO(updatedAssignment);
            return ResponseEntity.ok(assignmentDTO);
        } else {
            return ResponseEntity.notFound().build();
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteAssignment(
            @PathVariable Long id,
            @RequestAttribute(AuthInterceptor.USER_ID) Long teacherId) {


        if (!isAssignmentOwner(id, teacherId)) {
            return ResponseEntity.status(403).body(Map.of("error", "You can only delete your own assignments"));
        }

        assignmentService.deleteAssignment(id);
        return ResponseEntity.ok(Map.of("message", "Assignment deleted successfully"));
    }



    private boolean isAssignmentOwner(Long assignmentId, Long currentTeacherId) {
        AssignmentDTO assignment = assignmentService.getAssignmentById(assignmentId);
        return assignment != null && assignment.getTeacherId().equals(currentTeacherId);
    }

}