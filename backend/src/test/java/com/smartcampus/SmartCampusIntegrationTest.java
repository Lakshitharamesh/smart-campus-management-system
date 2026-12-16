package com.smartcampus;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDateTime;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SmartCampusIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String loginAndGetToken(String email) throws Exception {
        String body = objectMapper.writeValueAsString(
                java.util.Map.of("email", email, "password", "TestOnlyDemoPassword123!"));
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("token").asText();
    }

    @Test
    void fullSystemIntegrationFlow() throws Exception {
        // 1. Health check
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));

        // 2. Prevent privilege escalation via self-registration
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Hacker\",\"email\":\"hack@smartcampus.edu\",\"password\":\"Pass123!\",\"role\":\"ADMIN\"}"))
                .andExpect(status().isBadRequest());

        // 3. Login all 4 roles
        String adminToken = loginAndGetToken("admin@smartcampus.edu");
        String facultyToken = loginAndGetToken("faculty@smartcampus.edu");
        String studentToken = loginAndGetToken("student@smartcampus.edu");
        String staffToken = loginAndGetToken("facility@smartcampus.edu");

        // 4. RBAC check: student cannot view access logs
        mockMvc.perform(get("/api/access-logs")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());

        // 5. Facility booking + conflict check + Admin approval
        String start = LocalDateTime.now().plusDays(3).withHour(10).withMinute(0).withSecond(0).withNano(0).toString();
        String end = LocalDateTime.now().plusDays(3).withHour(12).withMinute(0).withSecond(0).withNano(0).toString();
        String bookingReq = String.format("{\"facilityId\":1,\"title\":\"AI Seminar\",\"startTime\":\"%s\",\"endTime\":\"%s\"}", start, end);

        MvcResult bookingRes = mockMvc.perform(post("/api/bookings")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingReq))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn();
        long bookingId = objectMapper.readTree(bookingRes.getResponse().getContentAsString()).get("id").asLong();

        // Conflict check
        mockMvc.perform(post("/api/bookings")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingReq))
                .andExpect(status().isConflict());

        // Admin approves
        mockMvc.perform(patch("/api/bookings/" + bookingId + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"APPROVED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        // 6. Academics & 6-digit Attendance
        mockMvc.perform(get("/api/courses")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))));

        MvcResult sessRes = mockMvc.perform(post("/api/attendance/sessions")
                        .header("Authorization", "Bearer " + facultyToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"courseId\":1,\"durationMinutes\":20}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sessionCode").isNotEmpty())
                .andReturn();
        String sessionCode = objectMapper.readTree(sessRes.getResponse().getContentAsString()).get("sessionCode").asText();

        mockMvc.perform(post("/api/attendance/checkin")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sessionCode\":\"" + sessionCode + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PRESENT"));

        // 7. IoT Telemetry & Maintenance Tickets
        mockMvc.perform(post("/api/iot/simulate-tick")
                        .header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(4))));

        MvcResult ticketRes = mockMvc.perform(post("/api/tickets")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"facilityId\":1,\"title\":\"Projector flicker\",\"description\":\"HDMI loose\",\"priority\":\"MEDIUM\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andReturn();
        long ticketId = objectMapper.readTree(ticketRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(patch("/api/tickets/" + ticketId + "/status")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"RESOLVED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"));

        // 8. Campus Events & Access Logs
        mockMvc.perform(get("/api/events")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))));

        mockMvc.perform(post("/api/access-logs/simulate-scan")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"facilityId\":1,\"badgeCode\":\"STU-3001\",\"action\":\"ENTRY\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.action").value("ENTRY"));
    }
}
