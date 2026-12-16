package com.smartcampus.repository;

import com.smartcampus.entity.IotTelemetry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;

public interface IotTelemetryRepository extends JpaRepository<IotTelemetry, Long> {
    List<IotTelemetry> findTop20ByFacilityIdOrderByRecordedAtDesc(Long facilityId);

    @Query("SELECT t FROM IotTelemetry t WHERE t.id IN " +
           "(SELECT MAX(t2.id) FROM IotTelemetry t2 GROUP BY t2.facility.id)")
    List<IotTelemetry> findLatestPerFacility();
}
