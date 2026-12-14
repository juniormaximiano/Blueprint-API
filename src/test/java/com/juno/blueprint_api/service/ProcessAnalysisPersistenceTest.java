package com.juno.blueprint_api.service;

import com.juno.blueprint_api.BlueprintApiApplication;
import com.juno.blueprint_api.dto.response.AnalysisSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

import java.nio.file.Path;
import java.sql.DriverManager;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ProcessAnalysisPersistenceTest {
    @Test
    void readsAnAnalysisStoredBeforeTheJpaMigration(@TempDir Path tempDir) throws Exception {
        String url = "jdbc:h2:file:" + tempDir.resolve("blueprint").toAbsolutePath();
        UUID id = UUID.randomUUID();
        try (var connection = DriverManager.getConnection(url, "sa", "")) {
            ScriptUtils.executeSqlScript(connection, new ClassPathResource("db/analysis-schema.sql"));
            try (var insert = connection.prepareStatement(
                    "INSERT INTO process_analysis (id, result_json) VALUES (?, ?)")) {
                insert.setObject(1, id);
                insert.setString(2, """
                        {
                          "id": "%s",
                          "title": "Compras",
                          "type": "compras",
                          "status": "COMPLETED",
                          "summary": "Stored analysis",
                          "attentionPoints": [],
                          "recommendations": ["Review approvals"]
                        }
                        """.formatted(id));
                insert.executeUpdate();
            }
        }

        try (var context = startApplication(url, AnalysisSource.LOCAL, RestClient.create())) {
            MockMvcBuilders.webAppContextSetup((WebApplicationContext) context).build()
                    .perform(get("/api/v1/processes/{id}", id))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(id.toString()))
                    .andExpect(jsonPath("$.analysisSource").value("LOCAL"))
                    .andExpect(jsonPath("$.recommendations[0]").value("Review approvals"));
        }
    }

    @ParameterizedTest
    @EnumSource(AnalysisSource.class)
    void retrievesTheSameAnalysisAfterRestart(AnalysisSource source, @TempDir Path tempDir) throws Exception {
        String url = "jdbc:h2:file:" + tempDir.resolve("data/blueprint").toAbsolutePath();
        var clientBuilder = RestClient.builder();
        var server = MockRestServiceServer.bindTo(clientBuilder).build();
        var client = clientBuilder.build();
        if (source == AnalysisSource.LLM) {
            server.expect(requestTo("https://api.openai.com/v1/responses"))
                    .andRespond(withSuccess(openAiResponse(), MediaType.APPLICATION_JSON));
        }
        String location;
        String analysis;

        try (var context = startApplication(url, source, client)) {
            var mockMvc = MockMvcBuilders.webAppContextSetup((WebApplicationContext) context).build();
            var response = mockMvc.perform(post("/api/v1/processes")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                      "title": "Aprovação de compras",
                                      "description": "A equipe preenche uma planilha e precisa refazer a conferência.",
                                      "type": "compras"
                                    }
                                    """))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.analysisSource").value(source.name()))
                    .andReturn().getResponse();
            location = response.getHeader(HttpHeaders.LOCATION);
            assertNotNull(location);
            analysis = response.getContentAsString();
        }

        try (var context = startApplication(url, source, client)) {
            MockMvcBuilders.webAppContextSetup((WebApplicationContext) context).build()
                    .perform(get(location))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.analysisSource").value(source.name()))
                    .andExpect(content().json(analysis));
        }
        server.verify();
    }

    private ConfigurableApplicationContext startApplication(String url, AnalysisSource source, RestClient client) {
        return new SpringApplicationBuilder(BlueprintApiApplication.class)
                .initializers(context -> context.getBeanFactory().addBeanPostProcessor(new BeanPostProcessor() {
                    @Override
                    public Object postProcessAfterInitialization(Object bean, String name) {
                        if (bean instanceof OpenAiProcessAnalyzer && source == AnalysisSource.LLM) {
                            return new OpenAiProcessAnalyzer(new LocalProcessAnalyzer(), "test-key", "", client);
                        }
                        return bean;
                    }
                }))
                .run("--server.port=0", "--blueprint.storage.url=" + url, "--BLUEPRINT_LLM_API_KEY=");
    }

    private String openAiResponse() {
        return JsonMapper.builder().build().writeValueAsString(Map.of(
                "status", "completed",
                "output", List.of(Map.of("type", "message", "content", List.of(Map.of(
                        "type", "output_text", "text", """
                                {"summary":"A equipe confere a planilha.","attentionPoints":["Retrabalho"],
                                "recommendations":["Valide os dados antes da conferência."]}
                                """))))));
    }
}
