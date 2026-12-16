package com.smartcampus.controller;

import com.smartcampus.entity.Facility;
import com.smartcampus.entity.FacilityBooking;
import com.smartcampus.entity.User;
import com.smartcampus.repository.FacilityBookingRepository;
import com.smartcampus.repository.FacilityRepository;
import com.smartcampus.repository.UserRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class FacilityController {

    private final FacilityRepository facilityRepo;
    private final FacilityBookingRepository bookingRepo;
    private final UserRepository userRepo;

    public FacilityController(FacilityRepository facilityRepo, FacilityBookingRepository bookingRepo, UserRepository userRepo) {
        this.facilityRepo = facilityRepo;
        this.bookingRepo = bookingRepo;
        this.userRepo = userRepo;
    }

    @GetMapping("/facilities")
    public List<Facility> listFacilities() {
        return facilityRepo.findAll();
    }

    @PostMapping("/facilities")
    @PreAuthorize("hasAnyRole('ADMIN', 'FACILITY_STAFF')")
    public Facility createFacility(@RequestBody Facility facility) {
        return facilityRepo.save(facility);
    }

    @GetMapping("/bookings")
    public List<FacilityBooking> listBookings(Authentication auth) {
        User user = userRepo.findByEmail(auth.getName()).orElseThrow();
        if (user.getRole().name().equals("ADMIN") || user.getRole().name().equals("FACILITY_STAFF")) {
            return bookingRepo.findAllByOrderByStartTimeDesc();
        }
        return bookingRepo.findByUserIdOrderByStartTimeDesc(user.getId());
    }

    @PostMapping("/bookings")
    public FacilityBooking createBooking(@RequestBody Map<String, Object> req, Authentication auth) {
        User user = userRepo.findByEmail(auth.getName()).orElseThrow();
        Long facilityId = Long.valueOf(req.get("facilityId").toString());
        Facility facility = facilityRepo.findById(facilityId)
                .orElseThrow(() -> new IllegalArgumentException("Facility not found"));

        if (facility.getStatus() == Facility.FacilityStatus.MAINTENANCE) {
            throw new IllegalStateException("Facility is currently under maintenance");
        }

        LocalDateTime startTime = LocalDateTime.parse(req.get("startTime").toString());
        LocalDateTime endTime = LocalDateTime.parse(req.get("endTime").toString());
        if (!endTime.isAfter(startTime)) {
            throw new IllegalArgumentException("End time must be after start time");
        }

        List<FacilityBooking> conflicts = bookingRepo.findConflictingBookings(facilityId, startTime, endTime);
        if (!conflicts.isEmpty()) {
            throw new IllegalStateException("Time slot conflicts with an existing booking");
        }

        FacilityBooking booking = new FacilityBooking();
        booking.setFacility(facility);
        booking.setUser(user);
        booking.setTitle(req.get("title").toString());
        booking.setStartTime(startTime);
        booking.setEndTime(endTime);
        // Auto-approve for ADMIN/FACILITY_STAFF, otherwise PENDING
        if (user.getRole().name().equals("ADMIN") || user.getRole().name().equals("FACILITY_STAFF")) {
            booking.setStatus(FacilityBooking.BookingStatus.APPROVED);
            booking.setApprovedBy(user);
        } else {
            booking.setStatus(FacilityBooking.BookingStatus.PENDING);
        }
        return bookingRepo.save(booking);
    }

    @PatchMapping("/bookings/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'FACILITY_STAFF')")
    public FacilityBooking updateBookingStatus(@PathVariable Long id, @RequestBody Map<String, String> req, Authentication auth) {
        User approver = userRepo.findByEmail(auth.getName()).orElseThrow();
        FacilityBooking booking = bookingRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Booking not found"));
        booking.setStatus(FacilityBooking.BookingStatus.valueOf(req.get("status").toUpperCase()));
        booking.setApprovedBy(approver);
        return bookingRepo.save(booking);
    }
}
