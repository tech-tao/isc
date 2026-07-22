package com.techtao.isc.api.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class BenchmarkControllerIntegrationTest {

    @Autowired MockMvc mockMvc;

    @Test
    void benchmark_returns200WithEo5Compliant() throws Exception {
        mockMvc.perform(get("/api/v1/compliance/benchmark"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalTestCases").value(46))
            .andExpect(jsonPath("$.eo5Compliant").value(true))
            .andExpect(jsonPath("$.simpleRuleAccuracy",
                org.hamcrest.Matchers.greaterThanOrEqualTo(0.90)))
            .andExpect(jsonPath("$.complexRuleAccuracy",
                org.hamcrest.Matchers.greaterThanOrEqualTo(0.80)))
            .andExpect(jsonPath("$.packageResults").isArray())
            .andExpect(jsonPath("$.ruleResults").isArray());
    }
}
