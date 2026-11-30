package com.healthcare;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.healthcare.dto.MedicationReminderDTO;
import com.healthcare.entity.Patient;
import com.healthcare.entity.User;
import com.healthcare.entity.User.Role;
import com.healthcare.repository.MedicationReminderRepository;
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
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;

import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Tests for the Medication Reminder feature (Phase A of Smart Health Companion).
 * Covers CRUD operations, date validation, ownership isolation and auth checks.
 */
@SpringBootTest
@AutoConfigureMockMvc
class MedReminderFeatureTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private PatientRepository patientRepository;
    @Autowired private MedicationReminderRepository medReminderRepo;
    @Autowired private PasswordEncoder passwordEncoder;

    private static final String PASS_ALPHA = "AlphaPass@77";
    private static final String PASS_BETA  = "BetaPass@88";
    private static final String PASS_ADM   = "SysAdmin@99";

    private Patient alphaPatient;
    private Patient betaPatient;

    @BeforeEach
    void initTestData() {
        medReminderRepo.deleteAll();
        patientRepository.deleteAll();
        userRepository.deleteAll();

        User alphaUser = userRepository.save(
                new User("Alpha Tester", "alpha@medremtest.com",
                        passwordEncoder.encode(PASS_ALPHA), Role.PATIENT));
        User betaUser = userRepository.save(
                new User("Beta Tester", "beta@medremtest.com",
                        passwordEncoder.encode(PASS_BETA), Role.PATIENT));
        userRepository.save(
                new User("Admin Tester", "adm@medremtest.com",
                        passwordEncoder.encode(PASS_ADM), Role.ADMIN));

        alphaPatient = patientRepository.save(new Patient(alphaUser));
        betaPatient  = patientRepository.save(new Patient(betaUser));
    }

    // ---- Helper to build a valid creation payload ----
    private MedicationReminderDTO.CreateRequest buildCreateReq(
            String name, String dose, String sched,
            LocalDate start, LocalDate end) {
        MedicationReminderDTO.CreateRequest r = new MedicationReminderDTO.CreateRequest();
        r.setMedicationName(name);
        r.setDosage(dose);
        r.setSchedule(sched);
        r.setStartDate(start);
        r.setEndDate(end);
        return r;
    }

    // ================================================================
    // 1. Successful CRUD
    // ================================================================

    @Test
    void ownerCanCreateAndRetrieveReminder() throws Exception {
        MedicationReminderDTO.CreateRequest req = buildCreateReq(
                "Aspirin", "100mg", "Once daily",
                LocalDate.now(), LocalDate.now().plusDays(30));
        req.setInstructions("Take with food");

        MvcResult result = mockMvc.perform(post("/api/medication-reminders/patient/" + alphaPatient.getId())
                        .with(httpBasic("alpha@medremtest.com", PASS_ALPHA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.medicationName").value("Aspirin"))
                .andExpect(jsonPath("$.dosage").value("100mg"))
                .andExpect(jsonPath("$.schedule").value("Once daily"))
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.instructions").value("Take with food"))
                .andExpect(jsonPath("$.patientId").value(alphaPatient.getId()))
                .andReturn();

        // Extract created id and verify GET by id works
        String body = result.getResponse().getContentAsString();
        Long createdId = objectMapper.readTree(body).get("id").asLong();

        mockMvc.perform(get("/api/medication-reminders/" + createdId)
                        .with(httpBasic("alpha@medremtest.com", PASS_ALPHA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.medicationName").value("Aspirin"));
    }

    @Test
    void ownerCanListAllAndActiveReminders() throws Exception {
        // Create two reminders: one active, one deactivated
        MedicationReminderDTO.CreateRequest req1 = buildCreateReq(
                "Metformin", "500mg", "Twice daily",
                LocalDate.now().minusDays(10), LocalDate.now().plusDays(60));

        MedicationReminderDTO.CreateRequest req2 = buildCreateReq(
                "Ibuprofen", "200mg", "As needed",
                LocalDate.now().minusDays(5), LocalDate.now().plusDays(10));

        mockMvc.perform(post("/api/medication-reminders/patient/" + alphaPatient.getId())
                        .with(httpBasic("alpha@medremtest.com", PASS_ALPHA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req1)))
                .andExpect(status().isCreated());

        MvcResult r2 = mockMvc.perform(post("/api/medication-reminders/patient/" + alphaPatient.getId())
                        .with(httpBasic("alpha@medremtest.com", PASS_ALPHA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req2)))
                .andExpect(status().isCreated())
                .andReturn();

        // Deactivate the second reminder
        Long r2Id = objectMapper.readTree(r2.getResponse().getContentAsString()).get("id").asLong();
        MedicationReminderDTO.UpdateRequest deactivate = new MedicationReminderDTO.UpdateRequest();
        deactivate.setActive(false);
        mockMvc.perform(put("/api/medication-reminders/" + r2Id)
                        .with(httpBasic("alpha@medremtest.com", PASS_ALPHA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(deactivate)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));

        // List all — should return 2
        mockMvc.perform(get("/api/medication-reminders/patient/" + alphaPatient.getId())
                        .with(httpBasic("alpha@medremtest.com", PASS_ALPHA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));

        // List active — should return 1
        mockMvc.perform(get("/api/medication-reminders/patient/" + alphaPatient.getId() + "/active")
                        .with(httpBasic("alpha@medremtest.com", PASS_ALPHA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].medicationName").value("Metformin"));
    }

    @Test
    void ownerCanUpdateReminderFields() throws Exception {
        MedicationReminderDTO.CreateRequest req = buildCreateReq(
                "Lisinopril", "5mg", "Morning",
                LocalDate.now(), LocalDate.now().plusDays(90));

        MvcResult createResult = mockMvc.perform(post("/api/medication-reminders/patient/" + alphaPatient.getId())
                        .with(httpBasic("alpha@medremtest.com", PASS_ALPHA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();

        Long id = objectMapper.readTree(createResult.getResponse().getContentAsString()).get("id").asLong();

        MedicationReminderDTO.UpdateRequest upd = new MedicationReminderDTO.UpdateRequest();
        upd.setDosage("10mg");
        upd.setSchedule("Evening");
        upd.setInstructions("Updated instructions");

        mockMvc.perform(put("/api/medication-reminders/" + id)
                        .with(httpBasic("alpha@medremtest.com", PASS_ALPHA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(upd)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dosage").value("10mg"))
                .andExpect(jsonPath("$.schedule").value("Evening"))
                .andExpect(jsonPath("$.instructions").value("Updated instructions"))
                .andExpect(jsonPath("$.medicationName").value("Lisinopril")); // unchanged field preserved
    }

    @Test
    void ownerCanDeleteReminder() throws Exception {
        MedicationReminderDTO.CreateRequest req = buildCreateReq(
                "Omeprazole", "20mg", "Before breakfast",
                LocalDate.now(), null);

        MvcResult createResult = mockMvc.perform(post("/api/medication-reminders/patient/" + alphaPatient.getId())
                        .with(httpBasic("alpha@medremtest.com", PASS_ALPHA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();

        Long id = objectMapper.readTree(createResult.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(delete("/api/medication-reminders/" + id)
                        .with(httpBasic("alpha@medremtest.com", PASS_ALPHA)))
                .andExpect(status().isNoContent());

        // Confirm it is gone from patient's reminders list
        mockMvc.perform(get("/api/medication-reminders/patient/" + alphaPatient.getId())
                        .with(httpBasic("alpha@medremtest.com", PASS_ALPHA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // Confirm Admin querying the deleted ID receives 404
        mockMvc.perform(get("/api/medication-reminders/" + id)
                        .with(httpBasic("adm@medremtest.com", PASS_ADM)))
                .andExpect(status().isNotFound());
    }

    // ================================================================
    // 2. Date Validation
    // ================================================================

    @Test
    void endDateBeforeStartDateIsRejected() throws Exception {
        MedicationReminderDTO.CreateRequest req = buildCreateReq(
                "Atorvastatin", "40mg", "Nightly",
                LocalDate.of(2027, 6, 15), LocalDate.of(2027, 6, 1));

        mockMvc.perform(post("/api/medication-reminders/patient/" + alphaPatient.getId())
                        .with(httpBasic("alpha@medremtest.com", PASS_ALPHA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().is4xxClientError())
                .andExpect(jsonPath("$.message", containsString("End date cannot be before start date")));
    }

    @Test
    void updateEndDateBeforeStartDateIsRejected() throws Exception {
        MedicationReminderDTO.CreateRequest req = buildCreateReq(
                "Lisinopril", "10mg", "Daily",
                LocalDate.of(2027, 5, 10), LocalDate.of(2027, 5, 20));

        MvcResult createResult = mockMvc.perform(post("/api/medication-reminders/patient/" + alphaPatient.getId())
                        .with(httpBasic("alpha@medremtest.com", PASS_ALPHA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();

        Long id = objectMapper.readTree(createResult.getResponse().getContentAsString()).get("id").asLong();

        MedicationReminderDTO.UpdateRequest upd = new MedicationReminderDTO.UpdateRequest();
        upd.setEndDate(LocalDate.of(2027, 5, 1)); // before startDate 2027-05-10

        mockMvc.perform(put("/api/medication-reminders/" + id)
                        .with(httpBasic("alpha@medremtest.com", PASS_ALPHA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(upd)))
                .andExpect(status().is4xxClientError())
                .andExpect(jsonPath("$.message", containsString("End date cannot be before start date")));
    }

    @Test
    void missingRequiredFieldsReturns400() throws Exception {
        // Empty body — missing medicationName, dosage, schedule, startDate
        MedicationReminderDTO.CreateRequest emptyReq = new MedicationReminderDTO.CreateRequest();

        mockMvc.perform(post("/api/medication-reminders/patient/" + alphaPatient.getId())
                        .with(httpBasic("alpha@medremtest.com", PASS_ALPHA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(emptyReq)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.medicationName").exists())
                .andExpect(jsonPath("$.fieldErrors.dosage").exists())
                .andExpect(jsonPath("$.fieldErrors.schedule").exists())
                .andExpect(jsonPath("$.fieldErrors.startDate").exists());
    }

    // ================================================================
    // 3. Auth — unauthenticated access rejected
    // ================================================================

    @Test
    void unauthenticatedAccessReturns401() throws Exception {
        mockMvc.perform(get("/api/medication-reminders/patient/" + alphaPatient.getId()))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/medication-reminders/patient/" + alphaPatient.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized());
    }

    // ================================================================
    // 4. Cross-patient ownership isolation
    // ================================================================

    @Test
    void betaCannotAccessAlphaReminders() throws Exception {
        // Alpha creates a reminder
        MedicationReminderDTO.CreateRequest req = buildCreateReq(
                "Warfarin", "2mg", "Evening with dinner",
                LocalDate.now(), LocalDate.now().plusDays(180));

        MvcResult created = mockMvc.perform(post("/api/medication-reminders/patient/" + alphaPatient.getId())
                        .with(httpBasic("alpha@medremtest.com", PASS_ALPHA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();

        Long alphaReminderId = objectMapper.readTree(
                created.getResponse().getContentAsString()).get("id").asLong();

        // Beta cannot GET alpha's reminder by id
        mockMvc.perform(get("/api/medication-reminders/" + alphaReminderId)
                        .with(httpBasic("beta@medremtest.com", PASS_BETA)))
                .andExpect(status().isForbidden());

        // Beta cannot list alpha's reminders
        mockMvc.perform(get("/api/medication-reminders/patient/" + alphaPatient.getId())
                        .with(httpBasic("beta@medremtest.com", PASS_BETA)))
                .andExpect(status().isForbidden());

        // Beta cannot update alpha's reminder
        MedicationReminderDTO.UpdateRequest updReq = new MedicationReminderDTO.UpdateRequest();
        updReq.setDosage("999mg");
        mockMvc.perform(put("/api/medication-reminders/" + alphaReminderId)
                        .with(httpBasic("beta@medremtest.com", PASS_BETA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updReq)))
                .andExpect(status().isForbidden());

        // Beta cannot delete alpha's reminder
        mockMvc.perform(delete("/api/medication-reminders/" + alphaReminderId)
                        .with(httpBasic("beta@medremtest.com", PASS_BETA)))
                .andExpect(status().isForbidden());

        // Beta cannot create a reminder under alpha's patient id
        mockMvc.perform(post("/api/medication-reminders/patient/" + alphaPatient.getId())
                        .with(httpBasic("beta@medremtest.com", PASS_BETA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isForbidden());
    }

    // ================================================================
    // 5. Admin access
    // ================================================================

    @Test
    void adminCanAccessAnyPatientReminders() throws Exception {
        // Alpha creates a reminder
        MedicationReminderDTO.CreateRequest req = buildCreateReq(
                "Levothyroxine", "50mcg", "Morning empty stomach",
                LocalDate.now(), null);

        MvcResult created = mockMvc.perform(post("/api/medication-reminders/patient/" + alphaPatient.getId())
                        .with(httpBasic("alpha@medremtest.com", PASS_ALPHA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();

        Long remId = objectMapper.readTree(
                created.getResponse().getContentAsString()).get("id").asLong();

        // Admin can read it
        mockMvc.perform(get("/api/medication-reminders/" + remId)
                        .with(httpBasic("adm@medremtest.com", PASS_ADM)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.medicationName").value("Levothyroxine"));

        // Admin can list alpha's reminders
        mockMvc.perform(get("/api/medication-reminders/patient/" + alphaPatient.getId())
                        .with(httpBasic("adm@medremtest.com", PASS_ADM)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        // Admin can delete it
        mockMvc.perform(delete("/api/medication-reminders/" + remId)
                        .with(httpBasic("adm@medremtest.com", PASS_ADM)))
                .andExpect(status().isNoContent());
    }
}
