package com.healthcare;

import com.healthcare.service.DoctorService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class DatabaseFailureHandlingTests {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private DoctorService doctorService;

    @Test
    @WithMockUser(roles = "PATIENT")
    void databaseConnectionFailureReturns503SafelyWithoutLeakingDetails() throws Exception {
        when(doctorService.findAllDoctors())
                .thenThrow(new DataAccessResourceFailureException(
                        "Communications link failure to jdbc:mysql://internal-db-host:3306/healthcare_db"));

        mockMvc.perform(get("/api/doctors"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.error").value("Service Unavailable"))
                .andExpect(jsonPath("$.message").value("Database service is currently unavailable. Please try again later."))
                .andExpect(content().string(not(containsString("internal-db-host"))))
                .andExpect(content().string(not(containsString("jdbc:mysql"))));
    }
}
