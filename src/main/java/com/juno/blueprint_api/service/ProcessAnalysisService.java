package com.juno.blueprint_api.service;

import com.juno.blueprint_api.dto.request.AnalyzeProcessRequest;
import com.juno.blueprint_api.dto.response.AnalyzeProcessResponse;
import com.juno.blueprint_api.dto.response.AnalysisStatus;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ProcessAnalysisService {
    private final Map<UUID, AnalyzeProcessResponse> analyses = new ConcurrentHashMap<>();

    public AnalyzeProcessResponse analyze(AnalyzeProcessRequest request) {
        AnalyzeProcessResponse response = new AnalyzeProcessResponse(UUID.randomUUID(), request.title(), request.type(), AnalysisStatus.COMPLETED,
                request.description(), java.util.List.of(), java.util.List.of());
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
