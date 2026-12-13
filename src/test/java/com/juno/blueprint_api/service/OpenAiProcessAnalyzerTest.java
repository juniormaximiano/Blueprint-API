package com.juno.blueprint_api.service;

import com.juno.blueprint_api.dto.request.AnalyzeProcessRequest;
import com.juno.blueprint_api.dto.response.AnalysisSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;
import java.net.http.HttpTimeoutException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class OpenAiProcessAnalyzerTest {
    private static final String URL = "https://api.openai.com/v1/responses";
    private final AnalyzeProcessRequest request = new AnalyzeProcessRequest(
            "Compras", "A equipe preenche uma planilha manual.", "compras");
    private final LocalProcessAnalyzer localAnalyzer = new LocalProcessAnalyzer();
    private MockRestServiceServer server;
    private RestClient client;

    @BeforeEach
    void setUp() {
        var builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        client = builder.build();
    }

    @Test
    void usesLocalRulesWithoutSendingARequestWhenKeyIsBlank() {
        assertEquals(localAnalyzer.analyze(request), analyzer(" ", "").analyze(request));
        server.verify();
    }

    @Test
    void usesStructuredOutputWithOnlyAnApiKeyConfigured() {
        server.expect(requestTo(URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer test-key"))
                .andExpect(jsonPath("$.model").value("gpt-5-mini"))
                .andExpect(jsonPath("$.store").value(false))
                .andExpect(jsonPath("$.text.format.strict").value(true))
                .andRespond(withSuccess(completed("""
                        {"summary":"Análise do processo","attentionPoints":[],"recommendations":["Defina prazos"]}
                        """), MediaType.APPLICATION_JSON));

        var result = analyzer("test-key", "").analyze(request);

        assertEquals(new ProcessAnalyzer.Result(
                AnalysisSource.LLM, "Análise do processo", List.of(), List.of("Defina prazos")), result);
        server.verify();
    }

    @Test
    void usesLocalRulesOnProviderError() {
        server.expect(requestTo(URL))
                .andExpect(jsonPath("$.model").value("configured-model"))
                .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS));

        assertEquals(localAnalyzer.analyze(request), analyzer("test-key", "configured-model").analyze(request));
        server.verify();
    }

    @Test
    void usesLocalRulesWhenProviderReturnsAnInvalidAnalysis() {
        server.expect(requestTo(URL)).andRespond(withSuccess(completed("""
                {"summary":"Análise do processo","attentionPoints":[42],"recommendations":[]}
                """), MediaType.APPLICATION_JSON));

        assertEquals(localAnalyzer.analyze(request), analyzer("test-key", "").analyze(request));
        server.verify();
    }

    @Test
    void usesLocalRulesWhenProviderTimesOut() {
        server.expect(requestTo(URL)).andRespond(withException(new HttpTimeoutException("test timeout")));

        assertEquals(localAnalyzer.analyze(request), analyzer("test-key", "").analyze(request));
        server.verify();
    }

    @Test
    void usesLocalRulesWhenProviderRefusesToGenerateAnAnalysis() {
        server.expect(requestTo(URL)).andRespond(withSuccess("""
                {"status":"completed","output":[{"type":"message","content":[
                  {"type":"refusal","refusal":"Cannot provide an analysis"}
                ]}]}
                """, MediaType.APPLICATION_JSON));

        assertEquals(localAnalyzer.analyze(request), analyzer("test-key", "").analyze(request));
        server.verify();
    }

    private OpenAiProcessAnalyzer analyzer(String key, String model) {
        return new OpenAiProcessAnalyzer(localAnalyzer, key, model, client);
    }

    private String completed(String result) {
        return JsonMapper.builder().build().writeValueAsString(Map.of(
                "status", "completed",
                "output", List.of(
                        Map.of("type", "reasoning"),
                        Map.of("type", "message", "content",
                                List.of(Map.of("type", "output_text", "text", result))))));
    }
}
