package com.healthcare;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.healthcare.dto.AppointmentDTO;
import com.healthcare.dto.MedicalRecordDTO;
import com.healthcare.dto.UserDTO;
import com.healthcare.entity.Appointment;
import com.healthcare.entity.Appointment.Status;
import com.healthcare.entity.Doctor;
import com.healthcare.entity.MedicalRecord;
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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;

import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class HealthcareSecurityAndApiTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private DoctorRepository doctorRepository;

    @Autowired
    private AppointmentRepository appointmentRepository;

    @Autowired
    private MedicalRecordRepository medicalRecordRepository;

    @Autowired
    private FeedbackRepository feedbackRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private User adminUser;
    private User doctorUser;
    private User patientAUser;
    private User patientBUser;

    private Doctor doctor1;
    private Patient patientA;
    private Patient patientB;

    private Appointment appointmentA;
    private Appointment appointmentB;
    private MedicalRecord recordA;

    @BeforeEach
    void setUp() {
        medicalRecordRepository.deleteAll();
        feedbackRepository.deleteAll();
        appointmentRepository.deleteAll();
        patientRepository.deleteAll();
        doctorRepository.deleteAll();
        userRepository.deleteAll();

        adminUser = userRepository.save(new User(
                "System Admin", "admin@healthcare.com", passwordEncoder.encode("Admin@123"), Role.ADMIN));
        doctorUser = userRepository.save(new User(
                "Dr. Smith", "doc@healthcare.com", passwordEncoder.encode("Doctor@123"), Role.DOCTOR));
        patientAUser = userRepository.save(new User(
                "Patient Alpha", "patienta@healthcare.com", passwordEncoder.encode("Patient@123"), Role.PATIENT));
        patientBUser = userRepository.save(new User(
                "Patient Beta", "patientb@healthcare.com", passwordEncoder.encode("Patient@123"), Role.PATIENT));

        doctor1 = doctorRepository.save(new Doctor("Cardiology", "MD", doctorUser));
        patientA = patientRepository.save(new Patient(patientAUser));
        patientB = patientRepository.save(new Patient(patientBUser));

        appointmentA = new Appointment(LocalDateTime.now().plusDays(1), patientA, doctor1);
        appointmentA.setStatus(Status.COMPLETED);
        appointmentA.setReason("Annual Checkup");
        appointmentA = appointmentRepository.save(appointmentA);

        appointmentB = new Appointment(LocalDateTime.now().plusDays(2), patientB, doctor1);
        appointmentB.setStatus(Status.PENDING);
        appointmentB.setReason("Follow-up");
        appointmentB = appointmentRepository.save(appointmentB);

        recordA = new MedicalRecord("Hypertension", patientA, doctor1);
        recordA.setPrescription("Lisinopril 10mg");
        recordA.setAppointment(appointmentA);
        recordA = medicalRecordRepository.save(recordA);
    }

    // ---------------------------------------------------------------
    // 1. Registration, Login & Password Hash Protection
    // ---------------------------------------------------------------

    @Test
    void publicRegistrationCreatesPatientAndOmitsPasswordHash() throws Exception {
        UserDTO.RegistrationRequest req = new UserDTO.RegistrationRequest();
        req.setFullName("New Patient");
        req.setEmail("newpatient@healthcare.com");
        req.setPassword("SecurePass@123");
        req.setPhoneNumber("5551234567");

        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("newpatient@healthcare.com"))
                .andExpect(jsonPath("$.role").value("PATIENT"))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void publicRegistrationCannotCreateAdminOrDoctorAccount() throws Exception {
        UserDTO.RegistrationRequest adminReq = new UserDTO.RegistrationRequest();
        adminReq.setFullName("Fake Admin");
        adminReq.setEmail("fakeadmin@healthcare.com");
        adminReq.setPassword("SecurePass@123");
        adminReq.setRole(Role.ADMIN);

        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(adminReq)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        UserDTO.RegistrationRequest doctorReq = new UserDTO.RegistrationRequest();
        doctorReq.setFullName("Fake Doctor");
        doctorReq.setEmail("fakedoc@healthcare.com");
        doctorReq.setPassword("SecurePass@123");
        doctorReq.setRole(Role.DOCTOR);

        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(doctorReq)))
                .andExpect(status().isForbidden());
    }

    @Test
    void formLoginRedirectsToDashboardForValidCredentials() throws Exception {
        mockMvc.perform(formLogin("/login")
                        .user("patienta@healthcare.com")
                        .password("Patient@123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/dashboard"));
    }

    @Test
    void passwordHashesNeverExposedInUserListOrProfile() throws Exception {
        mockMvc.perform(get("/api/users")
                        .with(httpBasic("admin@healthcare.com", "Admin@123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].password").doesNotExist());

        mockMvc.perform(get("/api/users/" + patientAUser.getId())
                        .with(httpBasic("patienta@healthcare.com", "Patient@123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("patienta@healthcare.com"))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    // ---------------------------------------------------------------
    // 2. Role-Based Access Restrictions
    // ---------------------------------------------------------------

    @Test
    void roleBasedRestrictionsEnforcedOnEndpointsAndDashboards() throws Exception {
        // Patient cannot access Admin dashboard or Admin APIs
        mockMvc.perform(get("/admin/dashboard")
                        .with(httpBasic("patienta@healthcare.com", "Patient@123")))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/users")
                        .with(httpBasic("patienta@healthcare.com", "Patient@123")))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/jdbc-report")
                        .with(httpBasic("patienta@healthcare.com", "Patient@123")))
                .andExpect(status().isForbidden());

        // Admin can access Admin dashboard and JDBC report
        mockMvc.perform(get("/admin/dashboard")
                        .with(httpBasic("admin@healthcare.com", "Admin@123")))
                .andExpect(status().isOk());

        mockMvc.perform(get("/jdbc-report")
                        .with(httpBasic("admin@healthcare.com", "Admin@123")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Total appointments in database:")));

        // Doctor can access Doctor dashboard, not Admin dashboard
        mockMvc.perform(get("/doctor/dashboard")
                        .with(httpBasic("doc@healthcare.com", "Doctor@123")))
                .andExpect(status().isOk());

        mockMvc.perform(get("/admin/dashboard")
                        .with(httpBasic("doc@healthcare.com", "Doctor@123")))
                .andExpect(status().isForbidden());
    }

    // ---------------------------------------------------------------
    // 3. Authorization & Ownership Checks (Patients, Appointments, Records)
    // ---------------------------------------------------------------

    @Test
    void patientCannotAccessAnotherPatientsProfileOrRecords() throws Exception {
        // Patient A trying to read Patient B profile
        mockMvc.perform(get("/api/patients/" + patientB.getId())
                        .with(httpBasic("patienta@healthcare.com", "Patient@123")))
                .andExpect(status().isForbidden());

        // Patient B trying to read Patient A's medical record by ID
        mockMvc.perform(get("/api/medical-records/" + recordA.getId())
                        .with(httpBasic("patientb@healthcare.com", "Patient@123")))
                .andExpect(status().isForbidden());

        // Patient B trying to list Patient A's medical records
        mockMvc.perform(get("/api/medical-records/patient/" + patientA.getId())
                        .with(httpBasic("patientb@healthcare.com", "Patient@123")))
                .andExpect(status().isForbidden());

        // Unauthenticated user cannot access medical records
        mockMvc.perform(get("/api/medical-records/" + recordA.getId()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void ownerDoctorAndAdminCanAccessMedicalRecords() throws Exception {
        // Owning Patient A can read their own record
        mockMvc.perform(get("/api/medical-records/" + recordA.getId())
                        .with(httpBasic("patienta@healthcare.com", "Patient@123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.diagnosis").value("Hypertension"));

        // Authoring Doctor can read and update record
        mockMvc.perform(get("/api/medical-records/" + recordA.getId())
                        .with(httpBasic("doc@healthcare.com", "Doctor@123")))
                .andExpect(status().isOk());

        MedicalRecordDTO.UpdateRequest updateReq = new MedicalRecordDTO.UpdateRequest();
        updateReq.setDiagnosis("Controlled Hypertension");
        updateReq.setPrescription("Lisinopril 20mg");

        mockMvc.perform(put("/api/medical-records/" + recordA.getId())
                        .with(httpBasic("doc@healthcare.com", "Doctor@123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.diagnosis").value("Controlled Hypertension"));

        // Patient A cannot update their own medical record
        mockMvc.perform(put("/api/medical-records/" + recordA.getId())
                        .with(httpBasic("patienta@healthcare.com", "Patient@123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateReq)))
                .andExpect(status().isForbidden());
    }

    @Test
    void appointmentOwnershipChecksEnforced() throws Exception {
        // Patient A cannot view Patient B's appointment
        mockMvc.perform(get("/api/appointments/" + appointmentB.getId())
                        .with(httpBasic("patienta@healthcare.com", "Patient@123")))
                .andExpect(status().isForbidden());

        // Patient A cannot book appointment for Patient B
        AppointmentDTO.BookRequest bookReq = new AppointmentDTO.BookRequest();
        bookReq.setPatientId(patientB.getId());
        bookReq.setDoctorId(doctor1.getId());
        bookReq.setAppointmentDateTime(LocalDateTime.now().plusDays(10));
        bookReq.setReason("Unauthorized booking");

        mockMvc.perform(post("/api/appointments")
                        .with(httpBasic("patienta@healthcare.com", "Patient@123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(bookReq)))
                .andExpect(status().isForbidden());

        // Patient B cannot confirm their own appointment (Doctor/Admin only)
        mockMvc.perform(put("/api/appointments/" + appointmentB.getId() + "/confirm")
                        .with(httpBasic("patientb@healthcare.com", "Patient@123")))
                .andExpect(status().isForbidden());

        // Doctor CAN confirm Patient B's appointment
        mockMvc.perform(put("/api/appointments/" + appointmentB.getId() + "/confirm")
                        .with(httpBasic("doc@healthcare.com", "Doctor@123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));
    }

    // ---------------------------------------------------------------
    // 4. Validation & Exception Handling
    // ---------------------------------------------------------------

    @Test
    void validationErrorsReturnConsistent400Response() throws Exception {
        UserDTO.RegistrationRequest invalidReq = new UserDTO.RegistrationRequest();
        invalidReq.setFullName("A"); // too short (<2)
        invalidReq.setEmail("not-an-email");
        invalidReq.setPassword("short"); // <8 chars

        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidReq)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Validation failed for request parameters"))
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists())
                .andExpect(jsonPath("$.fieldErrors.fullName").exists());
    }

    @Test
    void malformedJsonReturns400WithoutStackTrace() throws Exception {
        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ invalid-json "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Malformed JSON request body"));
    }

    @Test
    void missingResourceReturns404() throws Exception {
        mockMvc.perform(delete("/api/doctors/999999")
                        .with(httpBasic("admin@healthcare.com", "Admin@123")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }
}
