package com.springdemo.educationsystem.Controller;

import com.springdemo.educationsystem.DTO.*;
import com.springdemo.educationsystem.Entity.Role;
import com.springdemo.educationsystem.Entity.User;
import com.springdemo.educationsystem.Repository.UserRepository;
import com.springdemo.educationsystem.Service.AdminSchoolStructureService;
import com.springdemo.educationsystem.Security.RequireRole;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/structure")
@CrossOrigin("*")
@RequireRole(value = "admin", message = "Access denied. Admin rights required.")
public class AdminSchoolStructureController {

    private final AdminSchoolStructureService adminSchoolStructureService;
    private final UserRepository userRepository;

    public AdminSchoolStructureController(AdminSchoolStructureService adminSchoolStructureService,
                                          UserRepository userRepository) {
        this.adminSchoolStructureService = adminSchoolStructureService;
        this.userRepository = userRepository;
    }

    @GetMapping("/schools/{schoolId}/classes")
    public ResponseEntity<?> getClassesBySchool(@PathVariable Long schoolId) {

        try {
            List<AdminSchoolClassDTO> classes = adminSchoolStructureService.getClassesBySchool(schoolId);
            return ResponseEntity.ok(classes);
        } catch (Exception e) {
            return badRequest(e);
        }
    }

    @GetMapping("/schools/{schoolId}/teachers")
    public ResponseEntity<?> getTeachersBySchool(@PathVariable Long schoolId) {

        try {
            return ResponseEntity.ok(adminSchoolStructureService.getTeachersBySchool(schoolId));
        } catch (Exception e) {
            return badRequest(e);
        }
    }

    @PostMapping("/classes")
    public ResponseEntity<?> createClass(@RequestBody AdminSchoolClassCreateDTO dto) {

        try {
            return ResponseEntity.ok(adminSchoolStructureService.createClass(dto));
        } catch (Exception e) {
            return badRequest(e);
        }
    }

    @PutMapping("/classes/{classId}")
    public ResponseEntity<?> updateClass(@PathVariable Long classId,
                                         @RequestBody AdminSchoolClassUpdateDTO dto) {

        try {
            return ResponseEntity.ok(adminSchoolStructureService.updateClass(classId, dto));
        } catch (Exception e) {
            return badRequest(e);
        }
    }

    @PutMapping("/classes/{classId}/archive")
    public ResponseEntity<?> archiveClass(@PathVariable Long classId) {

        try {
            return ResponseEntity.ok(adminSchoolStructureService.archiveClass(classId));
        } catch (Exception e) {
            return badRequest(e);
        }
    }

    @GetMapping("/classes/{classId}")
    public ResponseEntity<?> getClassDetails(@PathVariable Long classId) {

        try {
            return ResponseEntity.ok(adminSchoolStructureService.getClassDetails(classId));
        } catch (Exception e) {
            return badRequest(e);
        }
    }

    @GetMapping("/classes/{classId}/students")
    public ResponseEntity<?> getStudentsByClass(@PathVariable Long classId) {

        try {
            return ResponseEntity.ok(adminSchoolStructureService.getStudentsByClass(classId));
        } catch (Exception e) {
            return badRequest(e);
        }
    }

    @GetMapping("/schools/{schoolId}/students")
    public ResponseEntity<?> getStudentsBySchool(@PathVariable Long schoolId) {

        try {
            return ResponseEntity.ok(adminSchoolStructureService.getStudentsBySchool(schoolId));
        } catch (Exception e) {
            return badRequest(e);
        }
    }

    @GetMapping("/schools/{schoolId}/students/unassigned")
    public ResponseEntity<?> getUnassignedStudentsBySchool(@PathVariable Long schoolId) {

        try {
            return ResponseEntity.ok(adminSchoolStructureService.getUnassignedStudentsBySchool(schoolId));
        } catch (Exception e) {
            return badRequest(e);
        }
    }

    @PutMapping("/students/assign-class")
    public ResponseEntity<?> assignStudentToClass(@RequestBody AdminAssignStudentToClassDTO dto) {

        try {
            return ResponseEntity.ok(adminSchoolStructureService.assignStudentToClass(dto));
        } catch (Exception e) {
            return badRequest(e);
        }
    }

    @PutMapping("/students/transfer-class")
    public ResponseEntity<?> transferStudent(@RequestBody AdminTransferStudentDTO dto) {

        try {
            return ResponseEntity.ok(adminSchoolStructureService.transferStudent(dto));
        } catch (Exception e) {
            return badRequest(e);
        }
    }

    @PostMapping("/parent-child/link")
    public ResponseEntity<?> linkParentToStudent(@RequestBody AdminParentChildLinkDTO dto) {

        try {
            return ResponseEntity.ok(adminSchoolStructureService.linkParentToStudent(dto));
        } catch (Exception e) {
            return badRequest(e);
        }
    }

    @DeleteMapping("/parent-child/link")
    public ResponseEntity<?> unlinkParentFromStudent(@RequestParam Long parentId,
                                                     @RequestParam Long studentId) {

        try {
            adminSchoolStructureService.unlinkParentFromStudent(parentId, studentId);
            return ResponseEntity.ok(Map.of("message", "Parent-child link removed successfully"));
        } catch (Exception e) {
            return badRequest(e);
        }
    }

    @GetMapping("/parents/{parentId}/children")
    public ResponseEntity<?> getChildrenByParent(@PathVariable Long parentId) {

        try {
            return ResponseEntity.ok(adminSchoolStructureService.getChildrenByParent(parentId));
        } catch (Exception e) {
            return badRequest(e);
        }
    }

    @GetMapping("/students/{studentId}/parents")
    public ResponseEntity<?> getParentsByStudent(@PathVariable Long studentId) {

        try {
            return ResponseEntity.ok(adminSchoolStructureService.getParentsByStudent(studentId));
        } catch (Exception e) {
            return badRequest(e);
        }
    }

    @GetMapping("/schools/{schoolId}/parent-child-links")
    public ResponseEntity<?> getParentChildLinksBySchool(@PathVariable Long schoolId) {

        try {
            return ResponseEntity.ok(adminSchoolStructureService.getParentChildLinksBySchool(schoolId));
        } catch (Exception e) {
            return badRequest(e);
        }
    }

    @GetMapping("/schools/{schoolId}/parents")
    public ResponseEntity<?> getAvailableParentsBySchool(@PathVariable Long schoolId) {

        try {
            return ResponseEntity.ok(adminSchoolStructureService.getAvailableParentsBySchool(schoolId));
        } catch (Exception e) {
            return badRequest(e);
        }
    }




    private ResponseEntity<Map<String, String>> badRequest(Exception e) {
        return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
    }
}