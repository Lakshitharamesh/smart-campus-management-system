package com.smartcampus.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "facilities")
public class Facility {

    public enum FacilityType {
        CLASSROOM, LAB, AUDITORIUM, STUDY_ROOM
    }

    public enum FacilityStatus {
        AVAILABLE, MAINTENANCE
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String building;

    @Column(nullable = false)
    private String roomNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private FacilityType type;

    @Column(nullable = false)
    private Integer capacity;

    private String amenities;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private FacilityStatus status = FacilityStatus.AVAILABLE;

    public Facility() {}

    public Facility(String name, String building, String roomNumber, FacilityType type, Integer capacity, String amenities) {
        this.name = name;
        this.building = building;
        this.roomNumber = roomNumber;
        this.type = type;
        this.capacity = capacity;
        this.amenities = amenities;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getBuilding() { return building; }
    public void setBuilding(String building) { this.building = building; }
    public String getRoomNumber() { return roomNumber; }
    public void setRoomNumber(String roomNumber) { this.roomNumber = roomNumber; }
    public FacilityType getType() { return type; }
    public void setType(FacilityType type) { this.type = type; }
    public Integer getCapacity() { return capacity; }
    public void setCapacity(Integer capacity) { this.capacity = capacity; }
    public String getAmenities() { return amenities; }
    public void setAmenities(String amenities) { this.amenities = amenities; }
    public FacilityStatus getStatus() { return status; }
    public void setStatus(FacilityStatus status) { this.status = status; }
}
