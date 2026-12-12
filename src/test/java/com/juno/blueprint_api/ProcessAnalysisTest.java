package com.juno.blueprint_api;

import com.juno.blueprint_api.dto.request.AnalyzeProcessRequest;
import com.juno.blueprint_api.dto.response.AnalysisStatus;
import com.juno.blueprint_api.service.ProcessAnalysisService;
import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ProcessAnalysisTest {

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
        var service = new ProcessAnalysisService();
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
        var service = new ProcessAnalysisService();

        var response = service.analyze(new AnalyzeProcessRequest(
                "Compras", "A equipe precisa de " + keyword + ".", "compras"));

        assertEquals(List.of("O processo menciona espera ou aprovação."), response.attentionPoints());
    }

    @Test
    void ignoresKeywordsInsideOtherWords() {
        var service = new ProcessAnalysisService();

        var response = service.analyze(new AnalyzeProcessRequest(
                "Pesquisa", "A equipe tem esperança de melhorar a desmanualização.", "pesquisa"));

        assertTrue(response.attentionPoints().isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"Há retrabalho", "A equipe precisa refazer a conferência"})
    void detectsReworkAlongsideOtherRules(String step) {
        var service = new ProcessAnalysisService();

        var response = service.analyze(new AnalyzeProcessRequest(
                "Compras", "A equipe preenche uma planilha manual. " + step + ".", "compras"));

        assertEquals(List.of("O processo menciona trabalho manual.", "O processo menciona retrabalho."),
                response.attentionPoints());
        assertEquals(2, response.recommendations().size());
        assertTrue(response.recommendations().contains("Mapeie em quais etapas o trabalho volta para correção."));
    }

    @Test
    void requestsSpecificDetailsWhenNoRuleMatches() {
        var service = new ProcessAnalysisService();

        var response = service.analyze(new AnalyzeProcessRequest(
                "Conferência", "A equipe confere os pedidos recebidos durante o dia.", "compras"));

        assertEquals(AnalysisStatus.COMPLETED, response.status());
        assertTrue(response.attentionPoints().isEmpty());
        assertEquals("A análise precisa de mais detalhes para identificar pontos de atenção.", response.summary());
        assertEquals(List.of("Informe as etapas, os responsáveis e os tempos de espera do processo."),
                response.recommendations());
    }
}
