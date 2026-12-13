package com.juno.blueprint_api;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.nio.file.Path;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ProcessAnalysisPersistenceTest {
    @Test
    void retrievesTheSameAnalysisAfterRestart(@TempDir Path tempDir) throws Exception {
        String url = "jdbc:h2:file:" + tempDir.resolve("data/blueprint").toAbsolutePath();
        String location;
        String analysis;

        try (var context = startApplication(url)) {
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
                    .andReturn().getResponse();
            location = response.getHeader(HttpHeaders.LOCATION);
            analysis = response.getContentAsString();
        }

        try (var context = startApplication(url)) {
            MockMvcBuilders.webAppContextSetup((WebApplicationContext) context).build()
                    .perform(get(location))
                    .andExpect(status().isOk())
                    .andExpect(content().json(analysis));
        }
    }

    private ConfigurableApplicationContext startApplication(String url) {
        return new SpringApplicationBuilder(BlueprintApiApplication.class)
                .run("--server.port=0", "--blueprint.storage.url=" + url, "--BLUEPRINT_LLM_API_KEY=");
    }
}
