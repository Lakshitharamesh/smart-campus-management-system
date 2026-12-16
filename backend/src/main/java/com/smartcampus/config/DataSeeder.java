package com.smartcampus.config;

import com.smartcampus.entity.*;
import com.smartcampus.repository.*;
import com.smartcampus.service.IotSimulatorService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepo;
    private final FacilityRepository facilityRepo;
    private final FacilityBookingRepository bookingRepo;
    private final CourseRepository courseRepo;
    private final EnrollmentRepository enrollmentRepo;
    private final AttendanceSessionRepository sessionRepo;
    private final AttendanceRecordRepository recordRepo;
    private final MaintenanceTicketRepository ticketRepo;
    private final CampusEventRepository eventRepo;
    private final AccessLogRepository accessLogRepo;
    private final IotSimulatorService iotSimulatorService;
    private final PasswordEncoder passwordEncoder;
    private final boolean seedEnabled;
    private final String demoPassword;

    public DataSeeder(
            UserRepository userRepo,
            FacilityRepository facilityRepo,
            FacilityBookingRepository bookingRepo,
            CourseRepository courseRepo,
            EnrollmentRepository enrollmentRepo,
            AttendanceSessionRepository sessionRepo,
            AttendanceRecordRepository recordRepo,
            MaintenanceTicketRepository ticketRepo,
            CampusEventRepository eventRepo,
            AccessLogRepository accessLogRepo,
            IotSimulatorService iotSimulatorService,
            PasswordEncoder passwordEncoder,
            @Value("${app.seed.enabled:false}") boolean seedEnabled,
            @Value("${app.seed.demo-password:}") String demoPassword) {
        this.userRepo = userRepo;
        this.facilityRepo = facilityRepo;
        this.bookingRepo = bookingRepo;
        this.courseRepo = courseRepo;
        this.enrollmentRepo = enrollmentRepo;
        this.sessionRepo = sessionRepo;
        this.recordRepo = recordRepo;
        this.ticketRepo = ticketRepo;
        this.eventRepo = eventRepo;
        this.accessLogRepo = accessLogRepo;
        this.iotSimulatorService = iotSimulatorService;
        this.passwordEncoder = passwordEncoder;
        this.seedEnabled = seedEnabled;
        this.demoPassword = demoPassword;
    }

    @Override
    public void run(String... args) {
        if (!seedEnabled || demoPassword == null || demoPassword.isBlank() || userRepo.count() > 0) {
            return;
        }

        String defaultPwd = passwordEncoder.encode(demoPassword);

        User admin = userRepo.save(new User("Dr. Elena Vance", "admin@smartcampus.edu", defaultPwd, Role.ADMIN, "Administration", "ADM-1001"));
        User faculty = userRepo.save(new User("Prof. Marcus Chen", "faculty@smartcampus.edu", defaultPwd, Role.FACULTY, "Computer Science", "FAC-2001"));
        User student = userRepo.save(new User("Aarav Patel", "student@smartcampus.edu", defaultPwd, Role.STUDENT, "Computer Science", "STU-3001"));
        User student2 = userRepo.save(new User("Maya Lin", "maya.lin@smartcampus.edu", defaultPwd, Role.STUDENT, "Data Science", "STU-3002"));
        User staff = userRepo.save(new User("Carlos Rivera", "facility@smartcampus.edu", defaultPwd, Role.FACILITY_STAFF, "Facilities & Security", "SEC-4001"));

        Facility f1 = facilityRepo.save(new Facility("Smart Lecture Hall A", "Innovation Block", "101", Facility.FacilityType.CLASSROOM, 60, "4K Projector, Smart Board, IoT HVAC"));
        Facility f2 = facilityRepo.save(new Facility("AI & Robotics Lab", "Engineering Wing", "204", Facility.FacilityType.LAB, 35, "Workstations, GPU Cluster, Smart Locks"));
        Facility f3 = facilityRepo.save(new Facility("Main Auditorium", "Central Hub", "001", Facility.FacilityType.AUDITORIUM, 250, "Stage Audio, Dual Projectors, Live Stream"));
        Facility f4 = facilityRepo.save(new Facility("Collaborative Pod B", "Library Annex", "302", Facility.FacilityType.STUDY_ROOM, 12, "Whiteboard Wall, Wireless Display"));

        FacilityBooking b1 = new FacilityBooking();
        b1.setFacility(f1);
        b1.setUser(faculty);
        b1.setTitle("CS-401 Guest Lecture: Distributed AI");
        b1.setStartTime(LocalDateTime.now().plusHours(2));
        b1.setEndTime(LocalDateTime.now().plusHours(4));
        b1.setStatus(FacilityBooking.BookingStatus.APPROVED);
        b1.setApprovedBy(admin);
        bookingRepo.save(b1);

        FacilityBooking b2 = new FacilityBooking();
        b2.setFacility(f4);
        b2.setUser(student);
        b2.setTitle("Hackathon Team Prep");
        b2.setStartTime(LocalDateTime.now().plusDays(1).withHour(14).withMinute(0));
        b2.setEndTime(LocalDateTime.now().plusDays(1).withHour(16).withMinute(0));
        b2.setStatus(FacilityBooking.BookingStatus.PENDING);
        bookingRepo.save(b2);

        Course c1 = courseRepo.save(new Course("CS401", "Smart Systems & IoT Architecture", faculty, f1, "Mon / Wed", "09:30", "11:00", "Fall 2026"));
        Course c2 = courseRepo.save(new Course("CS405", "Applied Machine Learning Lab", faculty, f2, "Tue / Thu", "14:00", "15:30", "Fall 2026"));

        enrollmentRepo.saveAll(List.of(
                new Enrollment(c1, student),
                new Enrollment(c1, student2),
                new Enrollment(c2, student)
        ));

        AttendanceSession session = new AttendanceSession();
        session.setCourse(c1);
        session.setFaculty(faculty);
        session.setSessionCode("482910");
        session.setQrToken("SCMS-ATT-482910");
        session.setExpiresAt(LocalDateTime.now().plusHours(6));
        session = sessionRepo.save(session);

        AttendanceRecord rec = new AttendanceRecord();
        rec.setSession(session);
        rec.setStudent(student2);
        rec.setStatus(AttendanceRecord.AttendanceStatus.PRESENT);
        rec.setMethod(AttendanceRecord.CheckInMethod.QR_CODE);
        recordRepo.save(rec);

        MaintenanceTicket t1 = new MaintenanceTicket();
        t1.setFacility(f2);
        t1.setReportedBy(faculty);
        t1.setAssignedTo(staff);
        t1.setTitle("HVAC Cooling Fluctuation in Lab 204");
        t1.setDescription("Temperature sensor spiked above 26C during afternoon lab session.");
        t1.setPriority(MaintenanceTicket.Priority.HIGH);
        t1.setStatus(MaintenanceTicket.TicketStatus.IN_PROGRESS);
        ticketRepo.save(t1);

        MaintenanceTicket t2 = new MaintenanceTicket();
        t2.setFacility(f4);
        t2.setReportedBy(student);
        t2.setTitle("Wireless Display Dongle Missing");
        t2.setDescription("HDMI/USB-C wireless cast adapter in Pod B needs replacement.");
        t2.setPriority(MaintenanceTicket.Priority.LOW);
        t2.setStatus(MaintenanceTicket.TicketStatus.OPEN);
        ticketRepo.save(t2);

        CampusEvent e1 = new CampusEvent();
        e1.setTitle("Annual Smart Campus Hackathon 2026");
        e1.setDescription("24-hour sustainability & campus automation hackathon. Open to all departments.");
        e1.setLocation("Main Auditorium");
        e1.setEventTime(LocalDateTime.now().plusDays(5).withHour(10).withMinute(0));
        e1.setCategory(CampusEvent.EventCategory.EVENT);
        e1.setCreatedBy(admin);
        eventRepo.save(e1);

        CampusEvent e2 = new CampusEvent();
        e2.setTitle("Scheduled Power & Network Maintenance");
        e2.setDescription("Engineering Wing backup generator test on Sunday 06:00 - 07:30.");
        e2.setLocation("Engineering Wing");
        e2.setEventTime(LocalDateTime.now().plusDays(2).withHour(6).withMinute(0));
        e2.setCategory(CampusEvent.EventCategory.NOTICE);
        e2.setCreatedBy(staff);
        eventRepo.save(e2);

        AccessLog log1 = new AccessLog();
        log1.setUser(student);
        log1.setFacility(f1);
        log1.setAction(AccessLog.AccessAction.ENTRY);
        log1.setBadgeCode(student.getCampusIdCode());
        log1.setTimestamp(LocalDateTime.now().minusMinutes(42));
        accessLogRepo.save(log1);

        AccessLog log2 = new AccessLog();
        log2.setUser(faculty);
        log2.setFacility(f2);
        log2.setAction(AccessLog.AccessAction.ENTRY);
        log2.setBadgeCode(faculty.getCampusIdCode());
        log2.setTimestamp(LocalDateTime.now().minusMinutes(18));
        accessLogRepo.save(log2);

        AccessLog log3 = new AccessLog();
        log3.setFacility(f2);
        log3.setAction(AccessLog.AccessAction.DENIED);
        log3.setBadgeCode("UNKNOWN-9912");
        log3.setTimestamp(LocalDateTime.now().minusMinutes(7));
        accessLogRepo.save(log3);

        // Seed initial IoT telemetry snapshot immediately
        iotSimulatorService.generateTelemetryTick();
    }
}
