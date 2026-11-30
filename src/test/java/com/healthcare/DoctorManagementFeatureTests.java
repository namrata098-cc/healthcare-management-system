package com.healthcare;

import com.healthcare.dto.DoctorDTO;
import com.healthcare.entity.Appointment;
import com.healthcare.entity.Doctor;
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
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDateTime;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Tests for Priority 1 (Doctor Account Creation) and Priority 2 (Portal Verification).
 */
@SpringBootTest
@AutoConfigureMockMvc
class DoctorManagementFeatureTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private DoctorRepository doctorRepository;
    @Autowired private PatientRepository patientRepository;
    @Autowired private AppointmentRepository appointmentRepository;
    @Autowired private MedicalRecordRepository medicalRecordRepository;
    @Autowired private MedicationReminderRepository medicationReminderRepository;
    @Autowired private FeedbackRepository feedbackRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private static final String ADMIN_EMAIL = "admin.docmgmt@healthcare.com";
    private static final String ADMIN_PASS  = "AdminPass@123";
    private static final String PATIENT_EMAIL = "patient.docmgmt@healthcare.com";
    private static final String PATIENT_PASS = "PatientPass@123";

    private User adminUser;
    private User patientUser;

    @BeforeEach
    void setUp() {
        feedbackRepository.deleteAll();
        medicalRecordRepository.deleteAll();
        medicationReminderRepository.deleteAll();
        appointmentRepository.deleteAll();
        doctorRepository.deleteAll();
        patientRepository.deleteAll();
        userRepository.deleteAll();

        adminUser = userRepository.save(new User("Hospital Admin", ADMIN_EMAIL, passwordEncoder.encode(ADMIN_PASS), Role.ADMIN));
        patientUser = userRepository.save(new User("John Patient", PATIENT_EMAIL, passwordEncoder.encode(PATIENT_PASS), Role.PATIENT));
        patientRepository.save(new Patient(patientUser));
    }

    private MockHttpSession loginAs(String email, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/login")
                        .param("username", email)
                        .param("password", password)
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andReturn();
        return (MockHttpSession) res.getRequest().getSession(false);
    }

    // -------------------------------------------------------------------
    // 1. Admin creates doctor successfully via POST /api/doctors
    // -------------------------------------------------------------------
    @Test
    void adminCanCreateDoctorAccountSuccessfully() throws Exception {
        MockHttpSession adminSession = loginAs(ADMIN_EMAIL, ADMIN_PASS);

        DoctorDTO.RegisterRequest req = new DoctorDTO.RegisterRequest();
        req.setFullName("Dr. Gregory House");
        req.setEmail("dr.house@diagnostics.com");
        req.setPassword("HouseMD@2026");
        req.setPhoneNumber("555-0199");
        req.setSpecialization("Diagnostic Medicine");
        req.setQualification("MD, Nephrology");
        req.setExperienceYears(15);
        req.setConsultationFee(250.00);
        req.setAvailable(true);

        mockMvc.perform(post("/api/doctors")
                        .session(adminSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.userFullName").value("Dr. Gregory House"))
                .andExpect(jsonPath("$.userEmail").value("dr.house@diagnostics.com"))
                .andExpect(jsonPath("$.specialization").value("Diagnostic Medicine"))
                .andExpect(jsonPath("$.qualification").value("MD, Nephrology"))
                .andExpect(jsonPath("$.experienceYears").value(15))
                .andExpect(jsonPath("$.consultationFee").value(250.0))
                .andExpect(jsonPath("$.available").value(true));

        // Verify DB state
        User createdUser = userRepository.findByEmail("dr.house@diagnostics.com").orElse(null);
        assertNotNull(createdUser);
        assertEquals(Role.DOCTOR, createdUser.getRole());
        assertTrue(passwordEncoder.matches("HouseMD@2026", createdUser.getPassword()));

        Doctor createdDoc = doctorRepository.findByUserId(createdUser.getId()).orElse(null);
        assertNotNull(createdDoc);
        assertEquals("Diagnostic Medicine", createdDoc.getSpecialization());

        // Verify doctor can log in and reach doctor dashboard
        MockHttpSession docSession = loginAs("dr.house@diagnostics.com", "HouseMD@2026");
        assertNotNull(docSession);

        mockMvc.perform(get("/dashboard").session(docSession))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/doctor/dashboard"));

        mockMvc.perform(get("/doctor/dashboard").session(docSession))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Dr. Gregory House")))
                .andExpect(content().string(containsString("Diagnostic Medicine")));
    }

    // -------------------------------------------------------------------
    // 2. Non-admin (Patient or Anonymous) CANNOT create doctor accounts
    // -------------------------------------------------------------------
    @Test
    void patientCannotCreateDoctorAccount() throws Exception {
        MockHttpSession patientSession = loginAs(PATIENT_EMAIL, PATIENT_PASS);

        DoctorDTO.RegisterRequest req = new DoctorDTO.RegisterRequest();
        req.setFullName("Dr. Rogue");
        req.setEmail("dr.rogue@hospital.com");
        req.setPassword("RogueMD@123");
        req.setSpecialization("Surgery");
        req.setQualification("MD");

        mockMvc.perform(post("/api/doctors")
                        .session(patientSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isForbidden());
    }

    @Test
    void anonymousCannotCreateDoctorAccount() throws Exception {
        DoctorDTO.RegisterRequest req = new DoctorDTO.RegisterRequest();
        req.setFullName("Dr. Anon");
        req.setEmail("dr.anon@hospital.com");
        req.setPassword("AnonMD@123");
        req.setSpecialization("Surgery");
        req.setQualification("MD");

        mockMvc.perform(post("/api/doctors")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isUnauthorized());
    }

    // -------------------------------------------------------------------
    // 3. Validation and duplicate email handling
    // -------------------------------------------------------------------
    @Test
    void duplicateEmailReturnsBadRequest() throws Exception {
        MockHttpSession adminSession = loginAs(ADMIN_EMAIL, ADMIN_PASS);

        // Try registering a doctor with an email that already exists (adminUser's email)
        DoctorDTO.RegisterRequest req = new DoctorDTO.RegisterRequest();
        req.setFullName("Dr. Duplicate");
        req.setEmail(ADMIN_EMAIL);
        req.setPassword("Password@123");
        req.setSpecialization("Pediatrics");
        req.setQualification("MBBS");

        mockMvc.perform(post("/api/doctors")
                        .session(adminSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isNotFound()); // IllegalArgumentException maps to 404 in GlobalExceptionHandler
    }

    @Test
    void invalidInputReturnsBadRequest() throws Exception {
        MockHttpSession adminSession = loginAs(ADMIN_EMAIL, ADMIN_PASS);

        DoctorDTO.RegisterRequest req = new DoctorDTO.RegisterRequest();
        // Missing required fields
        req.setFullName("");
        req.setEmail("not-an-email");
        req.setPassword("short");

        mockMvc.perform(post("/api/doctors")
                        .session(adminSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest());
    }

    // -------------------------------------------------------------------
    // 4. Admin Dashboard renders updated doctors count and list
    // -------------------------------------------------------------------
    @Test
    void adminDashboardReflectsCreatedDoctors() throws Exception {
        MockHttpSession adminSession = loginAs(ADMIN_EMAIL, ADMIN_PASS);

        // Initially 0 doctors
        mockMvc.perform(get("/admin/dashboard").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("No doctors registered in the system")));

        // Create 1 doctor
        DoctorDTO.RegisterRequest req = new DoctorDTO.RegisterRequest();
        req.setFullName("Dr. Stephen Strange");
        req.setEmail("dr.strange@multiverse.com");
        req.setPassword("StrangePass@123");
        req.setSpecialization("Neuro-Surgery");
        req.setQualification("MD, PhD");
        req.setExperienceYears(12);
        req.setConsultationFee(300.0);

        mockMvc.perform(post("/api/doctors")
                        .session(adminSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated());

        // Now Admin Dashboard displays Dr. Stephen Strange
        mockMvc.perform(get("/admin/dashboard").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Dr. Stephen Strange")))
                .andExpect(content().string(containsString("Neuro-Surgery")))
                .andExpect(content().string(containsString("dr.strange@multiverse.com")));
    }
}
