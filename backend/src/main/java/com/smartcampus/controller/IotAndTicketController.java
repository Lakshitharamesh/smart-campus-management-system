package com.smartcampus.controller;

import com.smartcampus.entity.*;
import com.smartcampus.repository.*;
import com.smartcampus.service.IotSimulatorService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class IotAndTicketController {

    private final IotTelemetryRepository telemetryRepo;
    private final MaintenanceTicketRepository ticketRepo;
    private final FacilityRepository facilityRepo;
    private final UserRepository userRepo;
    private final IotSimulatorService simulatorService;

    public IotAndTicketController(
            IotTelemetryRepository telemetryRepo,
            MaintenanceTicketRepository ticketRepo,
            FacilityRepository facilityRepo,
            UserRepository userRepo,
            IotSimulatorService simulatorService) {
        this.telemetryRepo = telemetryRepo;
        this.ticketRepo = ticketRepo;
        this.facilityRepo = facilityRepo;
        this.userRepo = userRepo;
        this.simulatorService = simulatorService;
    }

    @GetMapping("/iot/latest")
    public List<IotTelemetry> getLatestTelemetry() {
        return telemetryRepo.findLatestPerFacility();
    }

    @GetMapping("/iot/history/{facilityId}")
    public List<IotTelemetry> getFacilityHistory(@PathVariable Long facilityId) {
        return telemetryRepo.findTop20ByFacilityIdOrderByRecordedAtDesc(facilityId);
    }

    @PostMapping("/iot/simulate-tick")
    @PreAuthorize("hasAnyRole('ADMIN', 'FACILITY_STAFF')")
    public List<IotTelemetry> triggerTick() {
        simulatorService.generateTelemetryTick();
        return telemetryRepo.findLatestPerFacility();
    }

    @GetMapping("/tickets")
    public List<MaintenanceTicket> listTickets() {
        return ticketRepo.findAllByOrderByCreatedAtDesc();
    }

    @PostMapping("/tickets")
    public MaintenanceTicket createTicket(@RequestBody Map<String, Object> req, Authentication auth) {
        User reporter = userRepo.findByEmail(auth.getName()).orElseThrow();
        Long facilityId = Long.valueOf(req.get("facilityId").toString());
        Facility facility = facilityRepo.findById(facilityId)
                .orElseThrow(() -> new IllegalArgumentException("Facility not found"));

        MaintenanceTicket ticket = new MaintenanceTicket();
        ticket.setFacility(facility);
        ticket.setReportedBy(reporter);
        ticket.setTitle(req.get("title").toString());
        ticket.setDescription(req.getOrDefault("description", "").toString());
        if (req.containsKey("priority")) {
            ticket.setPriority(MaintenanceTicket.Priority.valueOf(req.get("priority").toString().toUpperCase()));
        }
        return ticketRepo.save(ticket);
    }

    @PatchMapping("/tickets/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'FACILITY_STAFF')")
    public MaintenanceTicket updateTicketStatus(@PathVariable Long id, @RequestBody Map<String, String> req, Authentication auth) {
        User staff = userRepo.findByEmail(auth.getName()).orElseThrow();
        MaintenanceTicket ticket = ticketRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Ticket not found"));
        MaintenanceTicket.TicketStatus status = MaintenanceTicket.TicketStatus.valueOf(req.get("status").toUpperCase());
        ticket.setStatus(status);
        ticket.setAssignedTo(staff);
        if (status == MaintenanceTicket.TicketStatus.RESOLVED) {
            ticket.setResolvedAt(LocalDateTime.now());
        }
        return ticketRepo.save(ticket);
    }
}
