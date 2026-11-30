package com.healthcare;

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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Tests verifying:
 * - /login shows registration tab by default.
 * - /login?mode=signin hides registration tab (sign-in-only view for Doctor/Admin portals).
 * - Landing page Doctor/Admin portal buttons link to /login?mode=signin.
 * - Role-based dashboard redirection after successful login.
 * - Privileged roles (DOCTOR, ADMIN) cannot self-register via POST /api/users.
 */
@SpringBootTest
@AutoConfigureMockMvc
class PortalLoginAndRedirectTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private AppointmentRepository appointmentRepository;
    @Autowired private MedicalRecordRepository medicalRecordRepository;
    @Autowired private MedicationReminderRepository medicationReminderRepository;
    @Autowired private FeedbackRepository feedbackRepository;
    @Autowired private PatientRepository patientRepository;
    @Autowired private DoctorRepository doctorRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private static final String PATIENT_EMAIL = "portal.patient@healthcare.com";
    private static final String DOCTOR_EMAIL  = "portal.doctor@healthcare.com";
    private static final String ADMIN_EMAIL   = "portal.admin@healthcare.com";
    private static final String PASSWORD      = "TestPass@123";

    @BeforeEach
    void setUp() {
        feedbackRepository.deleteAll();
        medicalRecordRepository.deleteAll();
        medicationReminderRepository.deleteAll();
        appointmentRepository.deleteAll();
        patientRepository.deleteAll();
        doctorRepository.deleteAll();
        userRepository.deleteAll();

        User patientUser = userRepository.save(new User("Portal Patient", PATIENT_EMAIL, passwordEncoder.encode(PASSWORD), Role.PATIENT));
        User doctorUser  = userRepository.save(new User("Portal Doctor",  DOCTOR_EMAIL,  passwordEncoder.encode(PASSWORD), Role.DOCTOR));
        User adminUser   = userRepository.save(new User("Portal Admin",   ADMIN_EMAIL,   passwordEncoder.encode(PASSWORD), Role.ADMIN));

        patientRepository.save(new Patient(patientUser));
        doctorRepository.save(new Doctor("General Medicine", "MD", doctorUser));
    }

    // -----------------------------------------------------------------------
    // 1. Login page — default mode: registration tab present
    // -----------------------------------------------------------------------

    @Test
    void loginPage_defaultMode_showsBothSignInAndRegisterTab() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Register Patient")))
                .andExpect(content().string(containsString("registerSection")))
                .andExpect(content().string(containsString("Sign In")));
    }

    // -----------------------------------------------------------------------
    // 2. Login page — sign-in-only mode: registration tab absent
    // -----------------------------------------------------------------------

    @Test
    void loginPage_signinMode_hidesRegisterTab() throws Exception {
        // The register tab button and registration form div must be absent from the DOM.
        // Note: 'registerSection' still appears as a string inside the showTab() JS function;
        // the meaningful check is on the HTML id attribute and the tab button text.
        mockMvc.perform(get("/login").param("mode", "signin"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Sign In")))
                .andExpect(content().string(containsString("Sign in to access your healthcare portal")))
                // Registration tab button must not be rendered
                .andExpect(content().string(not(containsString("Register Patient"))))
                // The registration form div must not be rendered (checked via its unique form id)
                .andExpect(content().string(not(containsString("id=\"registerForm\""))))
                .andExpect(content().string(not(containsString("id=\"regFullName\""))));
    }

    // -----------------------------------------------------------------------
    // 3. Unknown mode param is treated as default (registration visible)
    // -----------------------------------------------------------------------

    @Test
    void loginPage_unknownModeParam_treatedAsDefault() throws Exception {
        mockMvc.perform(get("/login").param("mode", "admin"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Register Patient")));
    }

    // -----------------------------------------------------------------------
    // 4. Landing page — Doctor and Admin portal buttons link to ?mode=signin
    // -----------------------------------------------------------------------

    @Test
    void landingPage_doctorAndAdminPortalButtons_linkToSignInMode() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/login?mode=signin")));
    }

    @Test
    void landingPage_patientPortalButton_linksToPlainLogin() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("href=\"/login\"")))
                .andExpect(content().string(containsString("Patient Sign In")));
    }

    // -----------------------------------------------------------------------
    // 5. Role-based redirect after successful login
    // -----------------------------------------------------------------------

    @Test
    void patientLogin_redirectsToPatientDashboard() throws Exception {
        mockMvc.perform(post("/login")
                        .param("username", PATIENT_EMAIL)
                        .param("password", PASSWORD)
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/dashboard"));
    }

    @Test
    void doctorLogin_redirectsToDoctorDashboard() throws Exception {
        mockMvc.perform(post("/login")
                        .param("username", DOCTOR_EMAIL)
                        .param("password", PASSWORD)
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/dashboard"));
    }

    @Test
    void adminLogin_redirectsToAdminDashboard() throws Exception {
        mockMvc.perform(post("/login")
                        .param("username", ADMIN_EMAIL)
                        .param("password", PASSWORD)
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/dashboard"));
    }

    // -----------------------------------------------------------------------
    // 6. /api/users always creates PATIENT — privileged self-registration blocked
    // -----------------------------------------------------------------------

    @Test
    void apiUsers_ignoresClientSuppliedRole_createsPatientOnly() throws Exception {
        // Submitting role=PATIENT explicitly works — returns 201
        String patientEmail = "new.patient.portal@healthcare.com";
        String patientBody = """
                {"fullName":"New Patient","email":"%s","password":"ValidPass@1","role":"PATIENT"}
                """.formatted(patientEmail);

        mockMvc.perform(post("/api/users")
                        .contentType("application/json")
                        .content(patientBody))
                .andExpect(status().isCreated());

        User created = userRepository.findByEmail(patientEmail).orElseThrow();
        org.junit.jupiter.api.Assertions.assertEquals(Role.PATIENT, created.getRole(),
                "POST /api/users must always create a PATIENT account");
    }

    @Test
    void apiUsers_rejectsAdminRoleRegistration_returns403() throws Exception {
        // Attempting to register as ADMIN via public endpoint must be rejected.
        // UserService throws SecurityException → GlobalExceptionHandler → 403.
        String body = """
                {"fullName":"Hacker","email":"hacker@healthcare.com","password":"Hack1234!","role":"ADMIN"}
                """;

        mockMvc.perform(post("/api/users")
                        .contentType("application/json")
                        .content(body))
                .andExpect(status().isForbidden());

        // The account must NOT exist
        org.junit.jupiter.api.Assertions.assertTrue(
                userRepository.findByEmail("hacker@healthcare.com").isEmpty(),
                "No user should be created when privileged-role registration is rejected");
    }

    @Test
    void apiUsers_rejectsDoctorRoleRegistration_returns403() throws Exception {
        String body = """
                {"fullName":"Fake Doctor","email":"fake.doctor@healthcare.com","password":"FakeDoc@1","role":"DOCTOR"}
                """;

        mockMvc.perform(post("/api/users")
                        .contentType("application/json")
                        .content(body))
                .andExpect(status().isForbidden());

        org.junit.jupiter.api.Assertions.assertTrue(
                userRepository.findByEmail("fake.doctor@healthcare.com").isEmpty(),
                "No user should be created when privileged-role registration is rejected");
    }
}
