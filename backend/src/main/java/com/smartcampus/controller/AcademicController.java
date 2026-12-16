package com.smartcampus.controller;

import com.smartcampus.entity.*;
import com.smartcampus.repository.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api")
public class AcademicController {

    private final CourseRepository courseRepo;
    private final EnrollmentRepository enrollmentRepo;
    private final AttendanceSessionRepository sessionRepo;
    private final AttendanceRecordRepository recordRepo;
    private final UserRepository userRepo;

    public AcademicController(
            CourseRepository courseRepo,
            EnrollmentRepository enrollmentRepo,
            AttendanceSessionRepository sessionRepo,
            AttendanceRecordRepository recordRepo,
            UserRepository userRepo) {
        this.courseRepo = courseRepo;
        this.enrollmentRepo = enrollmentRepo;
        this.sessionRepo = sessionRepo;
        this.recordRepo = recordRepo;
        this.userRepo = userRepo;
    }

    @GetMapping("/courses")
    public List<Course> listCourses(Authentication auth) {
        User user = userRepo.findByEmail(auth.getName()).orElseThrow();
        if (user.getRole() == Role.STUDENT) {
            return enrollmentRepo.findByStudentId(user.getId()).stream()
                    .map(Enrollment::getCourse)
                    .toList();
        } else if (user.getRole() == Role.FACULTY) {
            return courseRepo.findByFacultyId(user.getId());
        }
        return courseRepo.findAll();
    }

    @GetMapping("/attendance/sessions")
    public List<AttendanceSession> listSessions(Authentication auth) {
        User user = userRepo.findByEmail(auth.getName()).orElseThrow();
        if (user.getRole() == Role.STUDENT) {
            List<Long> courseIds = enrollmentRepo.findByStudentId(user.getId()).stream()
                    .map(e -> e.getCourse().getId()).toList();
            return sessionRepo.findAllByOrderByCreatedAtDesc().stream()
                    .filter(s -> courseIds.contains(s.getCourse().getId()))
                    .toList();
        }
        return sessionRepo.findAllByOrderByCreatedAtDesc();
    }

    @PostMapping("/attendance/sessions")
    @PreAuthorize("hasAnyRole('FACULTY', 'ADMIN')")
    public AttendanceSession createSession(@RequestBody Map<String, Object> req, Authentication auth) {
        User faculty = userRepo.findByEmail(auth.getName()).orElseThrow();
        Long courseId = Long.valueOf(req.get("courseId").toString());
        Course course = courseRepo.findById(courseId)
                .orElseThrow(() -> new IllegalArgumentException("Course not found"));

        int durationMinutes = req.containsKey("durationMinutes")
                ? Integer.parseInt(req.get("durationMinutes").toString())
                : 15;

        String code = String.format("%06d", new Random().nextInt(1000000));
        AttendanceSession session = new AttendanceSession();
        session.setCourse(course);
        session.setFaculty(faculty);
        session.setSessionCode(code);
        session.setQrToken("SCMS-ATT-" + code);
        session.setExpiresAt(LocalDateTime.now().plusMinutes(durationMinutes));
        return sessionRepo.save(session);
    }

    @PostMapping("/attendance/checkin")
    @PreAuthorize("hasRole('STUDENT')")
    public AttendanceRecord checkIn(@RequestBody Map<String, String> req, Authentication auth) {
        User student = userRepo.findByEmail(auth.getName()).orElseThrow();
        String code = req.getOrDefault("sessionCode", "").trim();
        if (code.startsWith("SCMS-ATT-")) {
            code = code.replace("SCMS-ATT-", "");
        }

        AttendanceSession session = sessionRepo.findTopBySessionCodeOrderByCreatedAtDesc(code)
                .orElseThrow(() -> new IllegalArgumentException("Invalid attendance code"));

        if (session.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new IllegalStateException("Attendance session has expired");
        }

        Optional<AttendanceRecord> existing = recordRepo.findBySessionIdAndStudentId(session.getId(), student.getId());
        if (existing.isPresent()) {
            return existing.get();
        }

        AttendanceRecord record = new AttendanceRecord();
        record.setSession(session);
        record.setStudent(student);
        record.setStatus(AttendanceRecord.AttendanceStatus.PRESENT);
        record.setMethod(AttendanceRecord.CheckInMethod.QR_CODE);
        return recordRepo.save(record);
    }

    @GetMapping("/attendance/sessions/{sessionId}/records")
    public List<AttendanceRecord> getSessionRecords(@PathVariable Long sessionId) {
        return recordRepo.findBySessionId(sessionId);
    }

    @GetMapping("/attendance/my-records")
    @PreAuthorize("hasRole('STUDENT')")
    public List<AttendanceRecord> getMyRecords(Authentication auth) {
        User student = userRepo.findByEmail(auth.getName()).orElseThrow();
        return recordRepo.findByStudentIdOrderByMarkedAtDesc(student.getId());
    }

    @PostMapping("/attendance/sessions/{sessionId}/manual")
    @PreAuthorize("hasAnyRole('FACULTY', 'ADMIN')")
    public AttendanceRecord manualMark(@PathVariable Long sessionId, @RequestBody Map<String, Object> req) {
        Long studentId = Long.valueOf(req.get("studentId").toString());
        AttendanceRecord.AttendanceStatus status = AttendanceRecord.AttendanceStatus.valueOf(req.get("status").toString().toUpperCase());

        AttendanceSession session = sessionRepo.findById(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("Session not found"));
        User student = userRepo.findById(studentId)
                .orElseThrow(() -> new IllegalArgumentException("Student not found"));

        AttendanceRecord record = recordRepo.findBySessionIdAndStudentId(sessionId, studentId)
                .orElseGet(AttendanceRecord::new);
        record.setSession(session);
        record.setStudent(student);
        record.setStatus(status);
        record.setMethod(AttendanceRecord.CheckInMethod.MANUAL);
        record.setMarkedAt(LocalDateTime.now());
        return recordRepo.save(record);
    }

    @GetMapping("/courses/{courseId}/students")
    @PreAuthorize("hasAnyRole('FACULTY', 'ADMIN')")
    public List<User> getCourseStudents(@PathVariable Long courseId) {
        return enrollmentRepo.findByCourseId(courseId).stream()
                .map(Enrollment::getStudent)
                .toList();
    }
}
