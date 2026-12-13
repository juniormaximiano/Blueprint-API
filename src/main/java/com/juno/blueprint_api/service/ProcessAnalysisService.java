package com.juno.blueprint_api.service;

import com.juno.blueprint_api.dto.request.AnalyzeProcessRequest;
import com.juno.blueprint_api.dto.response.AnalysisStatus;
import com.juno.blueprint_api.dto.response.AnalyzeProcessResponse;
import com.juno.blueprint_api.exception.AnalysisNotFoundException;
import com.juno.blueprint_api.repository.AnalysisRepository;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class ProcessAnalysisService {
    private final AnalysisRepository analyses;
    private final ProcessAnalyzer analyzer;

    public ProcessAnalysisService(AnalysisRepository analyses, ProcessAnalyzer analyzer) {
        this.analyses = analyses;
        this.analyzer = analyzer;
    }

    public AnalyzeProcessResponse analyze(AnalyzeProcessRequest request) {
        ProcessAnalyzer.Result result = analyzer.analyze(request);
        var response = new AnalyzeProcessResponse(
                UUID.randomUUID(), request.title(), request.type(), AnalysisStatus.COMPLETED,
                result.source(), result.summary(), result.attentionPoints(), result.recommendations());
        analyses.save(response);
        return response;
    }

    public AnalyzeProcessResponse findById(UUID id) {
        return analyses.findById(id).orElseThrow(AnalysisNotFoundException::new);
    }
}
