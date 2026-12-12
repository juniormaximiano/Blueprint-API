package com.juno.blueprint_api;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class ProcessAnalysisHttpTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    @Test
    void returnsStructuredErrorForMalformedAnalysisId() throws Exception {
        mockMvc.perform(get("/api/v1/processes/invalid-id"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Invalid value for 'id'"))
                .andExpect(jsonPath("$.path").value("/api/v1/processes/invalid-id"));
    }

    @Test
    void returnsStructuredErrorForMissingAnalysis() throws Exception {
        String path = "/api/v1/processes/00000000-0000-0000-0000-000000000000";
        mockMvc.perform(get(path))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Analysis not found"))
                .andExpect(jsonPath("$.path").value(path));
    }

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    void locationIncludesContextPathAndRetrievesCreatedAnalysis() throws Exception {
        var created = mockMvc.perform(post("/blueprint/api/v1/processes")
                        .contextPath("/blueprint")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Compras",
                                  "description": "A equipe preenche uma planilha manual.",
                                  "type": "compras"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.LOCATION, startsWith("/blueprint/api/v1/processes/")))
                .andReturn().getResponse();

        mockMvc.perform(get(created.getHeader(HttpHeaders.LOCATION)).contextPath("/blueprint"))
                .andExpect(status().isOk())
                .andExpect(content().json(created.getContentAsString()));
    }
}
