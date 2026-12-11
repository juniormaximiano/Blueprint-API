package com.juno.blueprint_api;

import com.juno.blueprint_api.dto.request.AnalyzeProcessRequest;
import com.juno.blueprint_api.dto.response.AnalysisStatus;
import com.juno.blueprint_api.service.ProcessAnalysisService;
import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;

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
        assertEquals(2, response.attentionPoints().size());
        assertEquals(2, response.recommendations().size());
        assertFalse(response.summary().contains(request.description()));
        assertEquals(response, service.findById(response.id()));
    }
}
