package com.smartcampus.repository;

import com.smartcampus.entity.EventRsvp;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface EventRsvpRepository extends JpaRepository<EventRsvp, Long> {
    List<EventRsvp> findByEventId(Long eventId);
    Optional<EventRsvp> findByEventIdAndUserId(Long eventId, Long userId);
    long countByEventId(Long eventId);
}
