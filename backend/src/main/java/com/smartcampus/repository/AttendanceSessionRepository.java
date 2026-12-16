package com.smartcampus.repository;

import com.smartcampus.entity.AttendanceSession;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface AttendanceSessionRepository extends JpaRepository<AttendanceSession, Long> {
    Optional<AttendanceSession> findTopBySessionCodeOrderByCreatedAtDesc(String sessionCode);
    List<AttendanceSession> findByCourseIdOrderByCreatedAtDesc(Long courseId);
    List<AttendanceSession> findAllByOrderByCreatedAtDesc();
}
