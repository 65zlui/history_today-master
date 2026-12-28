package com.animee.todayhistory.backend.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class ApiControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void health_returnsOk() throws Exception {
        mockMvc.perform(get("/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ok"));
    }

    @Test
    void dailyAlmanac_returnsSchemaCompatibleJson() throws Exception {
        mockMvc.perform(get("/laohuangli/d").param("date", "2026-12-29"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.error_code").value(0))
                .andExpect(jsonPath("$.result.yangli").value("2026-12-29"))
                .andExpect(jsonPath("$.result.yinli").isNotEmpty());
    }

    @Test
    void hourlyAlmanac_returnsTwelveItems() throws Exception {
        mockMvc.perform(get("/laohuangli/h").param("date", "2026-12-29"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.error_code").value(0))
                .andExpect(jsonPath("$.result.length()").value(12));
    }
}
