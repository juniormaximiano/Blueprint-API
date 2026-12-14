package com.juno.blueprint_api;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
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

@SpringBootTest(properties = "BLUEPRINT_LLM_API_KEY=")
class ProcessAnalysisHttpTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    void returnsErrorsForEveryInvalidField() throws Exception {
        mockMvc.perform(post("/api/v1/processes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "", "description": "Curta", "type": "compras"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.fieldErrors.title[0]").value("Title is required"))
                .andExpect(jsonPath("$.fieldErrors.description[0]")
                        .value("Description must have between 20 and 5000 characters"));
    }

    @Test
    void documentsLocationAndErrorResponses() throws Exception {
        String postResponses = "$.paths['/api/v1/processes'].post.responses";
        String getResponses = "$.paths['/api/v1/processes/{id}'].get.responses";
        String errorSchema = ".content['application/json'].schema['$ref']";
        String apiErrorResponse = "#/components/schemas/ApiErrorResponse";

        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath(postResponses + "['201'].headers.Location.schema.type").value("string"))
                .andExpect(jsonPath(postResponses + "['400']" + errorSchema).value(apiErrorResponse))
                .andExpect(jsonPath(getResponses + "['400']" + errorSchema).value(apiErrorResponse))
                .andExpect(jsonPath(getResponses + "['404']" + errorSchema).value(apiErrorResponse));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "{"})
    void returnsStructuredErrorForMissingOrMalformedBody(String body) throws Exception {
        mockMvc.perform(post("/api/v1/processes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Request body must contain valid JSON"))
                .andExpect(jsonPath("$.path").value("/api/v1/processes"))
                .andExpect(jsonPath("$.fieldErrors").doesNotHaveJsonPath());
    }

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
                .andExpect(jsonPath("$.fieldErrors").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.path").value(path));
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
                .andExpect(jsonPath("$.analysisSource").value("LOCAL"))
                .andExpect(content().json(created.getContentAsString()));
    }

    @Test
    void preservesTheEmptyAttentionPointsOfAStoredAnalysis() throws Exception {
        var created = mockMvc.perform(post("/api/v1/processes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Conferência",
                                  "description": "A equipe confere os pedidos recebidos durante o dia.",
                                  "type": "compras"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse();

        mockMvc.perform(get(created.getHeader(HttpHeaders.LOCATION)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.attentionPoints").isEmpty())
                .andExpect(jsonPath("$.recommendations[0]")
                        .value("Informe as etapas, os responsáveis e os tempos de espera do processo."))
                .andExpect(jsonPath("$.description").doesNotHaveJsonPath());
    }
}
