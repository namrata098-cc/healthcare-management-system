package com.healthcare;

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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration tests for the Patient Dashboard Smart Health Companion integration.
 * Verifies rendering of medication reminders, follow-up appointments, personal health timeline,
 * empty states, and role-based access restrictions.
 */
@SpringBootTest
@AutoConfigureMockMvc
class PatientDashboardIntegrationTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private AppointmentRepository appointmentRepository;
    @Autowired private MedicalRecordRepository medicalRecordRepository;
    @Autowired private MedicationReminderRepository medicationReminderRepository;
    @Autowired private FeedbackRepository feedbackRepository;
    @Autowired private PatientRepository patientRepository;
    @Autowired private DoctorRepository doctorRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private static final String P_ALPHA_PASS = "AlphaPatient@123";
    private static final String DOC_PASS     = "DoctorHouse@123";

    private Patient patientAlpha;
    private Patient patientEmpty;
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
                new User("Dr. Gregory House", "dr.house.dash@healthcare.com",
                        passwordEncoder.encode(DOC_PASS), Role.DOCTOR));
        User userAlpha = userRepository.save(
                new User("Patient Alpha", "alpha.dash@healthcare.com",
                        passwordEncoder.encode(P_ALPHA_PASS), Role.PATIENT));
        User userEmpty = userRepository.save(
                new User("Patient Empty", "empty.dash@healthcare.com",
                        passwordEncoder.encode("EmptyPass@123"), Role.PATIENT));

        doctorCardio = doctorRepository.save(new Doctor("Diagnostics", "MD", userDoc));
        patientAlpha = patientRepository.save(new Patient(userAlpha));
        patientEmpty = patientRepository.save(new Patient(userEmpty));
    }

    @Test
    void patientDashboardRendersSmartHealthSectionsWithData() throws Exception {
        // 1. Add medication reminder
        MedicationReminder med = new MedicationReminder(
                "Metformin", "500mg", "Twice daily",
                LocalDate.now().minusDays(1), LocalDate.now().plusDays(30), patientAlpha);
        medicationReminderRepository.save(med);

        // 2. Add upcoming follow-up appointment
        LocalDateTime appTime = LocalDateTime.now().plusDays(3).withHour(10).withMinute(0).withSecond(0).withNano(0);
        Appointment app = new Appointment(appTime, patientAlpha, doctorCardio, true);
        app.setStatus(Appointment.Status.CONFIRMED);
        app.setReason("Diabetes management review");
        appointmentRepository.save(app);

        // 3. Add medical record
        MedicalRecord record = new MedicalRecord("Type 2 Diabetes Review", patientAlpha, doctorCardio);
        record.setPrescription("Continue Metformin 500mg");
        medicalRecordRepository.save(record);

        mockMvc.perform(get("/patient/dashboard")
                        .with(httpBasic("alpha.dash@healthcare.com", P_ALPHA_PASS)))
                .andExpect(status().isOk())
                .andExpect(view().name("patient-dashboard"))
                .andExpect(model().attributeExists("currentUser", "patient", "medicationReminders", "upcomingFollowUps", "timelineEvents"))
                .andExpect(content().string(containsString("Patient Dashboard")))
                .andExpect(content().string(containsString("Metformin")))
                .andExpect(content().string(containsString("500mg")))
                .andExpect(content().string(containsString("Diabetes management review")))
                .andExpect(content().string(containsString("Personal Health Timeline")))
                .andExpect(content().string(containsString("Dr. Gregory House")));
    }

    @Test
    void patientDashboardRendersEmptyStatesWhenNoDataPresent() throws Exception {
        mockMvc.perform(get("/patient/dashboard")
                        .with(httpBasic("empty.dash@healthcare.com", "EmptyPass@123")))
                .andExpect(status().isOk())
                .andExpect(view().name("patient-dashboard"))
                .andExpect(content().string(containsString("No medication reminders active")))
                .andExpect(content().string(containsString("No upcoming follow-up appointments scheduled")))
                .andExpect(content().string(containsString("No health timeline events recorded yet")));
    }

    @Test
    void doctorCannotAccessPatientDashboard() throws Exception {
        mockMvc.perform(get("/patient/dashboard")
                        .with(httpBasic("dr.house.dash@healthcare.com", DOC_PASS)))
                .andExpect(status().isForbidden());
    }

    @Test
    void unauthenticatedAccessToPatientDashboardIsDenied() throws Exception {
        mockMvc.perform(get("/patient/dashboard"))
                .andExpect(status().isUnauthorized());
    }
}
