package com.smartcampus.service;

import com.smartcampus.entity.Facility;
import com.smartcampus.entity.IotTelemetry;
import com.smartcampus.repository.FacilityRepository;
import com.smartcampus.repository.IotTelemetryRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Random;

@Service
public class IotSimulatorService {

    private final FacilityRepository facilityRepository;
    private final IotTelemetryRepository telemetryRepository;
    private final Random random = new Random();

    public IotSimulatorService(FacilityRepository facilityRepository, IotTelemetryRepository telemetryRepository) {
        this.facilityRepository = facilityRepository;
        this.telemetryRepository = telemetryRepository;
    }

    @Scheduled(fixedRate = 10000)
    public void generateTelemetryTick() {
        List<Facility> facilities = facilityRepository.findAll();
        if (facilities.isEmpty()) return;

        for (Facility facility : facilities) {
            IotTelemetry t = new IotTelemetry();
            t.setFacility(facility);

            int maxCap = Math.max(facility.getCapacity(), 10);
            int occupancy = facility.getStatus() == Facility.FacilityStatus.MAINTENANCE
                    ? 0
                    : random.nextInt((int) (maxCap * 1.15) + 1);
            double temp = Math.round((20.5 + random.nextDouble() * 7.5) * 10.0) / 10.0;
            double energy = Math.round((1.5 + occupancy * 0.18 + random.nextDouble() * 4.0) * 100.0) / 100.0;

            t.setOccupancyCount(occupancy);
            t.setTemperatureC(temp);
            t.setEnergyKwh(energy);
            t.setLightingOn(occupancy > 0);
            t.setHvacStatus(temp > 25.0 ? "COOLING_HIGH" : (occupancy > 0 ? "AUTO_ECO" : "STANDBY"));

            if (occupancy > maxCap || temp > 27.0 || energy > 22.0) {
                t.setAlertLevel(IotTelemetry.AlertLevel.CRITICAL);
            } else if (occupancy > maxCap * 0.85 || temp > 25.5 || energy > 15.0) {
                t.setAlertLevel(IotTelemetry.AlertLevel.WARNING);
            } else {
                t.setAlertLevel(IotTelemetry.AlertLevel.NORMAL);
            }

            t.setRecordedAt(LocalDateTime.now());
            telemetryRepository.save(t);
        }
    }
}
