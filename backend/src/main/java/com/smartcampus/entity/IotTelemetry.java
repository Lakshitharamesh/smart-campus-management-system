package com.smartcampus.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "iot_telemetry")
public class IotTelemetry {

    public enum AlertLevel {
        NORMAL, WARNING, CRITICAL
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "facility_id")
    private Facility facility;

    private Integer occupancyCount;
    private Double temperatureC;
    private Double energyKwh;
    private Boolean lightingOn;
    private String hvacStatus;

    @Enumerated(EnumType.STRING)
    private AlertLevel alertLevel = AlertLevel.NORMAL;

    private LocalDateTime recordedAt = LocalDateTime.now();

    public IotTelemetry() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Facility getFacility() { return facility; }
    public void setFacility(Facility facility) { this.facility = facility; }
    public Integer getOccupancyCount() { return occupancyCount; }
    public void setOccupancyCount(Integer occupancyCount) { this.occupancyCount = occupancyCount; }
    public Double getTemperatureC() { return temperatureC; }
    public void setTemperatureC(Double temperatureC) { this.temperatureC = temperatureC; }
    public Double getEnergyKwh() { return energyKwh; }
    public void setEnergyKwh(Double energyKwh) { this.energyKwh = energyKwh; }
    public Boolean getLightingOn() { return lightingOn; }
    public void setLightingOn(Boolean lightingOn) { this.lightingOn = lightingOn; }
    public String getHvacStatus() { return hvacStatus; }
    public void setHvacStatus(String hvacStatus) { this.hvacStatus = hvacStatus; }
    public AlertLevel getAlertLevel() { return alertLevel; }
    public void setAlertLevel(AlertLevel alertLevel) { this.alertLevel = alertLevel; }
    public LocalDateTime getRecordedAt() { return recordedAt; }
    public void setRecordedAt(LocalDateTime recordedAt) { this.recordedAt = recordedAt; }
}
