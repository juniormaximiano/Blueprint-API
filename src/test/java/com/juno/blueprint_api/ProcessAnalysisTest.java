package com.juno.blueprint_api;

import com.juno.blueprint_api.dto.request.AnalyzeProcessRequest;
import com.juno.blueprint_api.dto.response.AnalysisSource;
import com.juno.blueprint_api.dto.response.AnalysisStatus;
import com.juno.blueprint_api.dto.response.AnalyzeProcessResponse;
import com.juno.blueprint_api.repository.InMemoryAnalysisRepository;
import com.juno.blueprint_api.service.LocalProcessAnalyzer;
import com.juno.blueprint_api.service.ProcessAnalysisService;
import com.juno.blueprint_api.service.ProcessAnalyzer;
import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ProcessAnalysisTest {
    private final ProcessAnalysisService service =
            new ProcessAnalysisService(new InMemoryAnalysisRepository(), new LocalProcessAnalyzer());

    @Test
    void readsAnalysesStoredBeforeTheSourceFieldWasIntroduced() {
        var stored = JsonMapper.builder().build().readValue("""
                {
                  "id": "35ca731a-82f4-4654-a57d-f8c541bd74c0",
                  "title": "Compras",
                  "type": "compras",
                  "status": "COMPLETED",
                  "summary": "Análise inicial concluída com regras locais.",
                  "attentionPoints": [],
                  "recommendations": []
                }
                """, AnalyzeProcessResponse.class);

        assertEquals(AnalysisSource.LOCAL, stored.analysisSource());
    }

    @Test
    void createsAndStoresAnalysisFromAnotherAnalyzer() {
        var request = new AnalyzeProcessRequest("Compras", "A equipe confere todos os pedidos.", "compras");
        var result = new ProcessAnalyzer.Result(
                AnalysisSource.LLM, "O processo exige conferência.", List.of("Conferência de pedidos"),
                List.of("Defina os critérios."));
        var customService = new ProcessAnalysisService(new InMemoryAnalysisRepository(), input -> {
            assertEquals(request, input);
            return result;
        });

        var response = customService.analyze(request);

        assertEquals(request.title(), response.title());
        assertEquals(request.type(), response.type());
        assertEquals(AnalysisStatus.COMPLETED, response.status());
        assertEquals(result.summary(), response.summary());
        assertEquals(AnalysisSource.LLM, response.analysisSource());
        assertEquals(result.attentionPoints(), response.attentionPoints());
        assertEquals(result.recommendations(), response.recommendations());
        assertEquals(response, customService.findById(response.id()));
    }

    @Test
    void rejectsMissingAndShortFields() {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var validator = factory.getValidator();
            var invalid = new AnalyzeProcessRequest("", "short", "");
            var violations = validator.validate(invalid);
            assertEquals(3, violations.size());
        }
    }

    @Test
    void createsAndRetrievesAnalysisWithKeywordSuggestions() {
        var request = new AnalyzeProcessRequest("Compras",
                "A equipe preenche uma planilha manual e espera aprovacao do gestor.", "compras");

        var response = service.analyze(request);

        assertEquals(AnalysisStatus.COMPLETED, response.status());
        assertEquals("Análise inicial concluída com regras locais.", response.summary());
        assertEquals(2, response.attentionPoints().size());
        assertEquals(2, response.recommendations().size());
        assertFalse(response.summary().contains(request.description()));
        assertEquals(response, service.findById(response.id()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"APROVAÇÃO", "aprovacao", "aprovações"})
    void detectsApprovalWithOrWithoutAccents(String keyword) {
        var response = service.analyze(new AnalyzeProcessRequest(
                "Compras", "A equipe precisa de " + keyword + ".", "compras"));

        assertEquals(List.of("O processo menciona espera ou aprovação."), response.attentionPoints());
    }

    @Test
    void ignoresKeywordsInsideOtherWords() {
        var response = service.analyze(new AnalyzeProcessRequest(
                "Pesquisa", "A equipe tem esperança de melhorar a desmanualização.", "pesquisa"));

        assertTrue(response.attentionPoints().isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"Há retrabalho", "A equipe precisa refazer a conferência"})
    void detectsReworkAlongsideOtherRules(String step) {
        var response = service.analyze(new AnalyzeProcessRequest(
                "Compras", "A equipe preenche uma planilha manual. " + step + ".", "compras"));

        assertEquals(List.of("O processo menciona trabalho manual.", "O processo menciona retrabalho."),
                response.attentionPoints());
        assertEquals(2, response.recommendations().size());
        assertTrue(response.recommendations().contains("Mapeie em quais etapas o trabalho volta para correção."));
    }

    @Test
    void requestsSpecificDetailsWhenNoRuleMatches() {
        var response = service.analyze(new AnalyzeProcessRequest(
                "Conferência", "A equipe confere os pedidos recebidos durante o dia.", "compras"));

        assertEquals(AnalysisStatus.COMPLETED, response.status());
        assertTrue(response.attentionPoints().isEmpty());
        assertEquals("A análise precisa de mais detalhes para identificar pontos de atenção.", response.summary());
        assertEquals(List.of("Informe as etapas, os responsáveis e os tempos de espera do processo."),
                response.recommendations());
    }
}
