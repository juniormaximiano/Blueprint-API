package com.juno.blueprint_api.service;

import com.juno.blueprint_api.dto.request.AnalyzeProcessRequest;
import com.juno.blueprint_api.dto.response.AnalyzeProcessResponse;
import com.juno.blueprint_api.dto.response.AnalysisStatus;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;
import java.util.UUID;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ProcessAnalysisService {
    private final Map<UUID, AnalyzeProcessResponse> analyses = new ConcurrentHashMap<>();

    public AnalyzeProcessResponse analyze(AnalyzeProcessRequest request) {
        String normalized = request.description().toLowerCase(Locale.ROOT);
        List<String> attentionPoints = new ArrayList<>();
        List<String> recommendations = new ArrayList<>();
        if (normalized.contains("manual") || normalized.contains("planilha")) {
            attentionPoints.add("O processo menciona trabalho manual.");
            recommendations.add("Avalie quais tarefas repetitivas podem ser automatizadas.");
        }
        if (normalized.contains("espera") || normalized.contains("aprova")) {
            attentionPoints.add("O processo menciona espera ou aprovacao.");
            recommendations.add("Defina prazos e responsaveis para cada etapa de aprovacao.");
        }
        if (attentionPoints.isEmpty()) {
            recommendations.add("Mapeie etapas, responsaveis e tempo de execucao antes de otimizar.");
        }
        String summary = request.description().length() > 180
                ? request.description().substring(0, 180) + "..."
                : request.description();
        AnalyzeProcessResponse response = new AnalyzeProcessResponse(UUID.randomUUID(), request.title(), request.type(), AnalysisStatus.COMPLETED,
                summary, List.copyOf(attentionPoints), List.copyOf(recommendations));
        analyses.put(response.id(), response);
        return response;
    }

    public AnalyzeProcessResponse findById(UUID id) {
        AnalyzeProcessResponse response = analyses.get(id);
        if (response == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Analysis not found");
        }
        return response;
    }
}
