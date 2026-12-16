package com.smartcampus.repository;

import com.smartcampus.entity.FacilityBooking;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.List;

public interface FacilityBookingRepository extends JpaRepository<FacilityBooking, Long> {
    List<FacilityBooking> findByUserIdOrderByStartTimeDesc(Long userId);
    List<FacilityBooking> findAllByOrderByStartTimeDesc();

    @Query("SELECT b FROM FacilityBooking b WHERE b.facility.id = :facilityId " +
           "AND b.status IN ('PENDING', 'APPROVED') " +
           "AND b.startTime < :endTime AND b.endTime > :startTime")
    List<FacilityBooking> findConflictingBookings(
            @Param("facilityId") Long facilityId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime);
}
