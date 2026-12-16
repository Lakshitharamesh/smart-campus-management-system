package com.smartcampus.controller;

import com.smartcampus.entity.*;
import com.smartcampus.repository.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api")
public class EventAndAccessController {

    private final CampusEventRepository eventRepo;
    private final EventRsvpRepository rsvpRepo;
    private final AccessLogRepository accessLogRepo;
    private final FacilityRepository facilityRepo;
    private final UserRepository userRepo;

    public EventAndAccessController(
            CampusEventRepository eventRepo,
            EventRsvpRepository rsvpRepo,
            AccessLogRepository accessLogRepo,
            FacilityRepository facilityRepo,
            UserRepository userRepo) {
        this.eventRepo = eventRepo;
        this.rsvpRepo = rsvpRepo;
        this.accessLogRepo = accessLogRepo;
        this.facilityRepo = facilityRepo;
        this.userRepo = userRepo;
    }

    @GetMapping("/events")
    public List<Map<String, Object>> listEvents(Authentication auth) {
        User currentUser = userRepo.findByEmail(auth.getName()).orElseThrow();
        return eventRepo.findAllByOrderByCreatedAtDesc().stream().map(event -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", event.getId());
            item.put("title", event.getTitle());
            item.put("description", event.getDescription());
            item.put("location", event.getLocation());
            item.put("eventTime", event.getEventTime());
            item.put("category", event.getCategory());
            item.put("createdBy", event.getCreatedBy().getName());
            item.put("rsvpCount", rsvpRepo.countByEventId(event.getId()));
            item.put("myRsvp", rsvpRepo.findByEventIdAndUserId(event.getId(), currentUser.getId())
                    .map(r -> r.getStatus().name()).orElse(null));
            return item;
        }).toList();
    }

    @PostMapping("/events")
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY', 'FACILITY_STAFF')")
    public CampusEvent createEvent(@RequestBody Map<String, Object> req, Authentication auth) {
        User creator = userRepo.findByEmail(auth.getName()).orElseThrow();
        CampusEvent event = new CampusEvent();
        event.setTitle(req.get("title").toString());
        event.setDescription(req.getOrDefault("description", "").toString());
        event.setLocation(req.getOrDefault("location", "Main Campus").toString());
        if (req.containsKey("eventTime") && req.get("eventTime") != null && !req.get("eventTime").toString().isBlank()) {
            event.setEventTime(LocalDateTime.parse(req.get("eventTime").toString()));
        } else {
            event.setEventTime(LocalDateTime.now().plusDays(1));
        }
        if (req.containsKey("category")) {
            event.setCategory(CampusEvent.EventCategory.valueOf(req.get("category").toString().toUpperCase()));
        }
        event.setCreatedBy(creator);
        return eventRepo.save(event);
    }

    @PostMapping("/events/{id}/rsvp")
    public Map<String, Object> toggleRsvp(@PathVariable Long id, @RequestBody Map<String, String> req, Authentication auth) {
        User user = userRepo.findByEmail(auth.getName()).orElseThrow();
        CampusEvent event = eventRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Event not found"));
        EventRsvp.RsvpStatus status = EventRsvp.RsvpStatus.valueOf(req.getOrDefault("status", "GOING").toUpperCase());

        EventRsvp rsvp = rsvpRepo.findByEventIdAndUserId(id, user.getId()).orElseGet(EventRsvp::new);
        rsvp.setEvent(event);
        rsvp.setUser(user);
        rsvp.setStatus(status);
        rsvpRepo.save(rsvp);

        return Map.of("rsvpCount", rsvpRepo.countByEventId(id), "myRsvp", status.name());
    }

    @GetMapping("/access-logs")
    @PreAuthorize("hasAnyRole('ADMIN', 'FACILITY_STAFF')")
    public List<AccessLog> listAccessLogs() {
        return accessLogRepo.findTop50ByOrderByTimestampDesc();
    }

    @PostMapping("/access-logs/simulate-scan")
    @PreAuthorize("hasAnyRole('ADMIN', 'FACILITY_STAFF')")
    public AccessLog simulateBadgeScan(@RequestBody Map<String, Object> req) {
        Long facilityId = Long.valueOf(req.get("facilityId").toString());
        String badgeCode = req.get("badgeCode").toString().trim();
        Facility facility = facilityRepo.findById(facilityId)
                .orElseThrow(() -> new IllegalArgumentException("Facility not found"));

        Optional<User> userOpt = userRepo.findByCampusIdCode(badgeCode);
        AccessLog log = new AccessLog();
        log.setFacility(facility);
        log.setBadgeCode(badgeCode);
        if (userOpt.isPresent()) {
            log.setUser(userOpt.get());
            String actionStr = req.getOrDefault("action", "ENTRY").toString().toUpperCase();
            log.setAction(AccessLog.AccessAction.valueOf(actionStr));
        } else {
            log.setAction(AccessLog.AccessAction.DENIED);
        }
        log.setTimestamp(LocalDateTime.now());
        return accessLogRepo.save(log);
    }
}
