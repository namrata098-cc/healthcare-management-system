package com.healthcare;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.healthcare.entity.Appointment;
import com.healthcare.entity.Doctor;
import com.healthcare.entity.MedicalRecord;
import com.healthcare.entity.MedicationReminder;
import com.healthcare.entity.Patient;
import com.healthcare.entity.User;
import com.healthcare.entity.User.Role;
import com.healthcare.repository.AppointmentRepository;
import com.healthcare.repository.DoctorRepository;
import com.healthcare.repository.FeedbackRepository;
import com.healthcare.repository.MedicalRecordRepository;
import com.healthcare.repository.MedicationReminderRepository;
import com.healthcare.repository.PatientRepository;
import com.healthcare.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests for the Personal Health Timeline (Phase C of Smart Health Companion).
 * Covers aggregation of appointments, medical records, and medication reminders,
 * newest-first chronological ordering, handling of empty/incomplete records, and access control.
 */
@SpringBootTest
@AutoConfigureMockMvc
class HealthTimelineFeatureTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private AppointmentRepository appointmentRepository;
    @Autowired private MedicalRecordRepository medicalRecordRepository;
    @Autowired private MedicationReminderRepository medicationReminderRepository;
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
        medicationReminderRepository.deleteAll();
        patientRepository.deleteAll();
        doctorRepository.deleteAll();
        userRepository.deleteAll();

        User userDoc = userRepository.save(
                new User("Dr. Gregory House", "dr.house@healthcare.com",
                        passwordEncoder.encode("Doctor@123"), Role.DOCTOR));
        User userAlpha = userRepository.save(
                new User("Patient Alpha", "alpha.timeline@healthcare.com",
                        passwordEncoder.encode(P_ALPHA_PASS), Role.PATIENT));
        User userBeta = userRepository.save(
                new User("Patient Beta", "beta.timeline@healthcare.com",
                        passwordEncoder.encode(P_BETA_PASS), Role.PATIENT));
        userRepository.save(
                new User("System Admin", "admin.timeline@healthcare.com",
                        passwordEncoder.encode(ADMIN_PASS), Role.ADMIN));

        doctorCardio = doctorRepository.save(new Doctor("Diagnostics", "MD", userDoc));
        patientAlpha = patientRepository.save(new Patient(userAlpha));
        patientBeta  = patientRepository.save(new Patient(userBeta));
    }

    @Test
    void timelineCombinesAllThreeEventTypesSortedNewestFirst() throws Exception {
        // 1. Medication reminder: start 5 days ago, end in 10 days
        LocalDate medStart = LocalDate.now().minusDays(5);
        LocalDate medEnd = LocalDate.now().plusDays(10);
        MedicationReminder med = new MedicationReminder("Lisinopril", "10mg", "Daily", medStart, medEnd, patientAlpha);
        med = medicationReminderRepository.save(med);

        // 2. Appointment scheduled 3 days in the future
        LocalDateTime appTime = LocalDateTime.now().plusDays(3).withHour(11).withMinute(0).withSecond(0).withNano(0);
        Appointment app = new Appointment(appTime, patientAlpha, doctorCardio, true);
        app.setStatus(Appointment.Status.CONFIRMED);
        app.setReason("Blood pressure check");
        app = appointmentRepository.save(app);

        // 3. Medical record dated 2 days ago (using JDBC update to simulate past date accurately)
        MedicalRecord record = new MedicalRecord("Stage 1 Hypertension", patientAlpha, doctorCardio);
        record.setPrescription("Lisinopril 10mg once daily");
        record.setFollowUpNotes("Re-evaluate in 2 weeks");
        record = medicalRecordRepository.save(record);

        LocalDateTime recordPastDate = LocalDateTime.now().minusDays(2).withHour(14).withMinute(30).withSecond(0).withNano(0);
        jdbcTemplate.update("UPDATE medical_records SET record_date = ? WHERE id = ?", recordPastDate, record.getId());

        // Expected chronological order (newest first):
        // [0] MEDICATION_END (in 10 days)
        // [1] APPOINTMENT (in 3 days)
        // [2] MEDICAL_RECORD (2 days ago)
        // [3] MEDICATION_START (5 days ago)

        mockMvc.perform(get("/api/timeline/patient/" + patientAlpha.getId())
                        .with(httpBasic("alpha.timeline@healthcare.com", P_ALPHA_PASS)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(4)))
                // Event 0: Medication End
                .andExpect(jsonPath("$[0].eventType").value("MEDICATION_END"))
                .andExpect(jsonPath("$[0].title", containsString("Lisinopril")))
                .andExpect(jsonPath("$[0].referenceId").value(med.getId()))
                // Event 1: Appointment
                .andExpect(jsonPath("$[1].eventType").value("APPOINTMENT"))
                .andExpect(jsonPath("$[1].title", containsString("Follow-up Appointment")))
                .andExpect(jsonPath("$[1].description", containsString("CONFIRMED")))
                .andExpect(jsonPath("$[1].referenceId").value(app.getId()))
                // Event 2: Medical Record
                .andExpect(jsonPath("$[2].eventType").value("MEDICAL_RECORD"))
                .andExpect(jsonPath("$[2].title", containsString("Hypertension")))
                .andExpect(jsonPath("$[2].description", containsString("Dr. Gregory House")))
                .andExpect(jsonPath("$[2].referenceId").value(record.getId()))
                // Event 3: Medication Start
                .andExpect(jsonPath("$[3].eventType").value("MEDICATION_START"))
                .andExpect(jsonPath("$[3].title", containsString("Lisinopril")))
                .andExpect(jsonPath("$[3].description", containsString("10mg")))
                .andExpect(jsonPath("$[3].referenceId").value(med.getId()));
    }

    @Test
    void emptyTimelineReturnsEmptyList() throws Exception {
        mockMvc.perform(get("/api/timeline/patient/" + patientBeta.getId())
                        .with(httpBasic("beta.timeline@healthcare.com", P_BETA_PASS)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void missingOrIncompleteRecordsHandledSafely() throws Exception {
        // Create an appointment with minimal/null optional fields (no reason, no notes)
        LocalDateTime appTime = LocalDateTime.now().plusDays(1).withHour(9).withMinute(0).withSecond(0).withNano(0);
        Appointment minimalApp = new Appointment(appTime, patientAlpha, doctorCardio);
        minimalApp.setReason(null);
        minimalApp.setNotes(null);
        appointmentRepository.save(minimalApp);

        // Create medication reminder with no end date
        MedicationReminder noEndMed = new MedicationReminder(
                "Aspirin", "81mg", "Morning", LocalDate.now(), null, patientAlpha);
        medicationReminderRepository.save(noEndMed);

        // Verify request succeeds and only 2 events are generated (appointment + medication start)
        mockMvc.perform(get("/api/timeline/patient/" + patientAlpha.getId())
                        .with(httpBasic("alpha.timeline@healthcare.com", P_ALPHA_PASS)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[*].eventType", containsInAnyOrder("APPOINTMENT", "MEDICATION_START")));

        // Non-existent patient lookup by Admin produces 404
        mockMvc.perform(get("/api/timeline/patient/999999")
                        .with(httpBasic("admin.timeline@healthcare.com", ADMIN_PASS)))
                .andExpect(status().isNotFound());
    }

    @Test
    void crossPatientAccessIsForbidden() throws Exception {
        // Patient Beta attempts to view Patient Alpha's timeline -> 403 Forbidden
        mockMvc.perform(get("/api/timeline/patient/" + patientAlpha.getId())
                        .with(httpBasic("beta.timeline@healthcare.com", P_BETA_PASS)))
                .andExpect(status().isForbidden());

        // Admin can access Patient Alpha's timeline -> 200 OK
        mockMvc.perform(get("/api/timeline/patient/" + patientAlpha.getId())
                        .with(httpBasic("admin.timeline@healthcare.com", ADMIN_PASS)))
                .andExpect(status().isOk());
    }

    @Test
    void unauthenticatedAccessReturns401() throws Exception {
        mockMvc.perform(get("/api/timeline/patient/" + patientAlpha.getId()))
                .andExpect(status().isUnauthorized());
    }
}
