package com.healthcare;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.healthcare.dto.AppointmentDTO;
import com.healthcare.entity.Appointment;
import com.healthcare.entity.Appointment.Status;
import com.healthcare.entity.Doctor;
import com.healthcare.entity.Patient;
import com.healthcare.entity.User;
import com.healthcare.entity.User.Role;
import com.healthcare.repository.AppointmentRepository;
import com.healthcare.repository.DoctorRepository;
import com.healthcare.repository.FeedbackRepository;
import com.healthcare.repository.MedicalRecordRepository;
import com.healthcare.repository.PatientRepository;
import com.healthcare.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;

import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Tests for Follow-up Appointment Reminders (Phase B of Smart Health Companion).
 * Covers follow-up identification, upcoming filtering, past exclusion, status handling,
 * and cross-patient security isolation.
 */
@SpringBootTest
@AutoConfigureMockMvc
class FollowUpAppointmentFeatureTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private AppointmentRepository appointmentRepository;
    @Autowired private MedicalRecordRepository medicalRecordRepository;
    @Autowired private FeedbackRepository feedbackRepository;
    @Autowired private PatientRepository patientRepository;
    @Autowired private DoctorRepository doctorRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JdbcTemplate jdbcTemplate;

    private static final String P_ALPHA_PASS = "AlphaPatient@123";
    private static final String P_BETA_PASS  = "BetaPatient@123";
    private static final String ADMIN_PASS   = "AdminRoot@123";

    private Patient patientAlpha;
    private Patient patientBeta;
    private Doctor doctorCardio;

    @BeforeEach
    void setupData() {
        medicalRecordRepository.deleteAll();
        feedbackRepository.deleteAll();
        appointmentRepository.deleteAll();
        patientRepository.deleteAll();
        doctorRepository.deleteAll();
        userRepository.deleteAll();

        User userDoc = userRepository.save(
                new User("Dr. Gregory", "doc.gregory@healthcare.com",
                        passwordEncoder.encode("Doctor@123"), Role.DOCTOR));
        User userAlpha = userRepository.save(
                new User("Patient Alpha", "alpha.followup@healthcare.com",
                        passwordEncoder.encode(P_ALPHA_PASS), Role.PATIENT));
        User userBeta = userRepository.save(
                new User("Patient Beta", "beta.followup@healthcare.com",
                        passwordEncoder.encode(P_BETA_PASS), Role.PATIENT));
        userRepository.save(
                new User("System Admin", "admin.followup@healthcare.com",
                        passwordEncoder.encode(ADMIN_PASS), Role.ADMIN));

        doctorCardio = doctorRepository.save(new Doctor("Cardiology", "MD", userDoc));
        patientAlpha = patientRepository.save(new Patient(userAlpha));
        patientBeta  = patientRepository.save(new Patient(userBeta));
    }

    @Test
    void patientCanRetrieveUpcomingFollowUpsSortedChronologically() throws Exception {
        LocalDateTime timeSoon = LocalDateTime.now().plusDays(2).withHour(10).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime timeLater = LocalDateTime.now().plusDays(5).withHour(14).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime timeGeneral = LocalDateTime.now().plusDays(3).withHour(11).withMinute(0).withSecond(0).withNano(0);

        // 1. Explicit follow-up flag = true
        Appointment app1 = new Appointment(timeSoon, patientAlpha, doctorCardio, true);
        app1.setStatus(Status.CONFIRMED);
        app1.setReason("Post-surgery review");
        appointmentRepository.save(app1);

        // 2. Reason contains "follow-up" -> identified as follow-up
        Appointment app2 = new Appointment(timeLater, patientAlpha, doctorCardio);
        app2.setStatus(Status.PENDING);
        app2.setReason("Cardiology follow-up consultation");
        appointmentRepository.save(app2);

        // 3. Regular appointment (not a follow-up)
        Appointment app3 = new Appointment(timeGeneral, patientAlpha, doctorCardio);
        app3.setStatus(Status.CONFIRMED);
        app3.setReason("General annual physical");
        appointmentRepository.save(app3);

        // Verify patient Alpha's upcoming follow-ups
        mockMvc.perform(get("/api/appointments/patient/" + patientAlpha.getId() + "/follow-ups")
                        .with(httpBasic("alpha.followup@healthcare.com", P_ALPHA_PASS)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                // Sorted chronologically: Day 2 first, then Day 5
                .andExpect(jsonPath("$[0].reason").value("Post-surgery review"))
                .andExpect(jsonPath("$[0].status").value("CONFIRMED"))
                .andExpect(jsonPath("$[0].doctorName").value("Dr. Gregory"))
                .andExpect(jsonPath("$[0].followUp").value(true))
                .andExpect(jsonPath("$[1].reason").value("Cardiology follow-up consultation"))
                .andExpect(jsonPath("$[1].status").value("PENDING"));
    }

    @Test
    void bookingFollowUpAppointmentPersistsIndicator() throws Exception {
        AppointmentDTO.BookRequest request = new AppointmentDTO.BookRequest();
        request.setPatientId(patientAlpha.getId());
        request.setDoctorId(doctorCardio.getId());
        request.setAppointmentDateTime(LocalDateTime.now().plusDays(4).withHour(10).withMinute(0).withSecond(0).withNano(0));
        request.setReason("Dermatology follow-up");
        request.setFollowUp(true);

        mockMvc.perform(post("/api/appointments")
                        .with(httpBasic("alpha.followup@healthcare.com", P_ALPHA_PASS))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.followUp").value(true))
                .andExpect(jsonPath("$.status").value("PENDING"));

        // Verify it appears in upcoming follow-ups endpoint
        mockMvc.perform(get("/api/appointments/patient/" + patientAlpha.getId() + "/follow-ups")
                        .with(httpBasic("alpha.followup@healthcare.com", P_ALPHA_PASS)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].followUp").value(true));
    }

    @Test
    void pastAppointmentsAreExcludedFromUpcomingFollowUps() throws Exception {
        LocalDateTime futureTime = LocalDateTime.now().plusDays(3).withHour(9).withMinute(0).withSecond(0).withNano(0);

        // Create upcoming follow-up
        Appointment futureApp = new Appointment(futureTime, patientAlpha, doctorCardio, true);
        futureApp.setStatus(Status.CONFIRMED);
        futureApp.setReason("Upcoming follow-up visit");
        appointmentRepository.save(futureApp);

        // Create an appointment and shift it to the past via JDBC
        LocalDateTime tempFuture = LocalDateTime.now().plusDays(10).withHour(15).withMinute(0).withSecond(0).withNano(0);
        Appointment pastApp = new Appointment(tempFuture, patientAlpha, doctorCardio, true);
        pastApp.setStatus(Status.COMPLETED);
        pastApp.setReason("Past follow-up visit");
        pastApp = appointmentRepository.save(pastApp);

        LocalDateTime pastTime = LocalDateTime.now().minusDays(5);
        jdbcTemplate.update("UPDATE appointments SET appointment_date_time = ? WHERE id = ?",
                pastTime, pastApp.getId());

        // Verify upcoming follow-ups excludes the past appointment
        mockMvc.perform(get("/api/appointments/patient/" + patientAlpha.getId() + "/follow-ups")
                        .with(httpBasic("alpha.followup@healthcare.com", P_ALPHA_PASS)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].reason").value("Upcoming follow-up visit"));
    }

    @Test
    void appointmentStatusFilteringWorksForFollowUps() throws Exception {
        LocalDateTime time1 = LocalDateTime.now().plusDays(2).withHour(10).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime time2 = LocalDateTime.now().plusDays(3).withHour(14).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime time3 = LocalDateTime.now().plusDays(4).withHour(16).withMinute(0).withSecond(0).withNano(0);

        Appointment confirmed = new Appointment(time1, patientAlpha, doctorCardio, true);
        confirmed.setStatus(Status.CONFIRMED);
        confirmed.setReason("Follow-up A");
        appointmentRepository.save(confirmed);

        Appointment pending = new Appointment(time2, patientAlpha, doctorCardio, true);
        pending.setStatus(Status.PENDING);
        pending.setReason("Follow-up B");
        appointmentRepository.save(pending);

        Appointment cancelled = new Appointment(time3, patientAlpha, doctorCardio, true);
        cancelled.setStatus(Status.CANCELLED);
        cancelled.setReason("Follow-up C");
        appointmentRepository.save(cancelled);

        // Default query excludes CANCELLED, includes CONFIRMED and PENDING
        mockMvc.perform(get("/api/appointments/patient/" + patientAlpha.getId() + "/follow-ups")
                        .with(httpBasic("alpha.followup@healthcare.com", P_ALPHA_PASS)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[*].status", containsInAnyOrder("CONFIRMED", "PENDING")));

        // Filter explicitly by CONFIRMED
        mockMvc.perform(get("/api/appointments/patient/" + patientAlpha.getId() + "/follow-ups?status=CONFIRMED")
                        .with(httpBasic("alpha.followup@healthcare.com", P_ALPHA_PASS)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].status").value("CONFIRMED"))
                .andExpect(jsonPath("$[0].reason").value("Follow-up A"));

        // Filter explicitly by CANCELLED
        mockMvc.perform(get("/api/appointments/patient/" + patientAlpha.getId() + "/follow-ups?status=CANCELLED")
                        .with(httpBasic("alpha.followup@healthcare.com", P_ALPHA_PASS)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].status").value("CANCELLED"))
                .andExpect(jsonPath("$[0].reason").value("Follow-up C"));
    }

    @Test
    void crossPatientOwnershipEnforcedForFollowUps() throws Exception {
        LocalDateTime time = LocalDateTime.now().plusDays(3).withHour(10).withMinute(0).withSecond(0).withNano(0);
        Appointment alphaApp = new Appointment(time, patientAlpha, doctorCardio, true);
        alphaApp.setStatus(Status.CONFIRMED);
        alphaApp.setReason("Alpha private follow-up");
        appointmentRepository.save(alphaApp);

        // Patient Beta attempts to access Patient Alpha's follow-ups -> 403 Forbidden
        mockMvc.perform(get("/api/appointments/patient/" + patientAlpha.getId() + "/follow-ups")
                        .with(httpBasic("beta.followup@healthcare.com", P_BETA_PASS)))
                .andExpect(status().isForbidden());

        // Unauthenticated access -> 401 Unauthorized
        mockMvc.perform(get("/api/appointments/patient/" + patientAlpha.getId() + "/follow-ups"))
                .andExpect(status().isUnauthorized());

        // Admin can access Patient Alpha's follow-ups
        mockMvc.perform(get("/api/appointments/patient/" + patientAlpha.getId() + "/follow-ups")
                        .with(httpBasic("admin.followup@healthcare.com", ADMIN_PASS)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].reason").value("Alpha private follow-up"));
    }
}
