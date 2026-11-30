package com.healthcare;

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
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Tests verifying the landing page role portals navigation links and the CSRF-protected logout flow.
 */
@SpringBootTest
@AutoConfigureMockMvc
class LogoutAndNavigationIntegrationTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private AppointmentRepository appointmentRepository;
    @Autowired private MedicalRecordRepository medicalRecordRepository;
    @Autowired private MedicationReminderRepository medicationReminderRepository;
    @Autowired private FeedbackRepository feedbackRepository;
    @Autowired private PatientRepository patientRepository;
    @Autowired private DoctorRepository doctorRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private static final String PATIENT_EMAIL = "alice.nav@healthcare.com";
    private static final String PATIENT_PASS = "AlicePass@123";

    @BeforeEach
    void setUp() {
        feedbackRepository.deleteAll();
        medicalRecordRepository.deleteAll();
        medicationReminderRepository.deleteAll();
        appointmentRepository.deleteAll();
        patientRepository.deleteAll();
        doctorRepository.deleteAll();
        userRepository.deleteAll();

        User patientUser = userRepository.save(
                new User("Alice Smith", PATIENT_EMAIL,
                        passwordEncoder.encode(PATIENT_PASS), Role.PATIENT));

        patientRepository.save(new Patient(patientUser));
    }

    @Test
    void landingPage_containsRolePortalsSection_andButtonsPointToLogin() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Dedicated Healthcare Portals")))
                .andExpect(content().string(containsString("Patient Portal")))
                .andExpect(content().string(containsString("Doctor Portal")))
                .andExpect(content().string(containsString("Administrator Console")))
                .andExpect(content().string(containsString("Patient Sign In")))
                .andExpect(content().string(containsString("Doctor Sign In")))
                .andExpect(content().string(containsString("Admin Sign In")))
                .andExpect(content().string(containsString("Smart Health Companion")))
                .andExpect(content().string(containsString("href=\"/login\"")));
    }

    @Test
    void logoutWithoutCsrf_returns403Forbidden() throws Exception {
        mockMvc.perform(post("/logout"))
                .andExpect(status().isForbidden());
    }

    @Test
    void logoutWithCsrf_succeeds_andRedirectsToRoot() throws Exception {
        mockMvc.perform(post("/logout").with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"));
    }

    @Test
    void authenticatedUser_afterLogout_cannotAccessProtectedDashboard() throws Exception {
        // 1. Log in via formLogin
        MvcResult loginResult = mockMvc.perform(post("/login")
                        .param("username", PATIENT_EMAIL)
                        .param("password", PATIENT_PASS)
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andReturn();

        MockHttpSession session = (MockHttpSession) loginResult.getRequest().getSession(false);

        // 2. Access dashboard using authenticated session
        mockMvc.perform(get("/patient/dashboard").session(session))
                .andExpect(status().isOk());

        // 3. Perform logout with session and CSRF
        MvcResult logoutResult = mockMvc.perform(post("/logout")
                        .session(session)
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"))
                .andReturn();

        // 4. Attempt to access protected dashboard with old session
        // When accessed without authentication, request is rejected (401 Unauthorized or redirect to login)
        mockMvc.perform(get("/patient/dashboard").session(session))
                .andExpect(status().isUnauthorized());
    }
}
