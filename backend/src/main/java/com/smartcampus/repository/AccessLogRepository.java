package com.smartcampus.repository;

import com.smartcampus.entity.AccessLog;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AccessLogRepository extends JpaRepository<AccessLog, Long> {
    List<AccessLog> findTop50ByOrderByTimestampDesc();
}
