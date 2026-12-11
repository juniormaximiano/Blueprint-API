package com.juno.blueprint_api.service;

import com.juno.blueprint_api.dto.request.AnalyzeProcessRequest;
import com.juno.blueprint_api.dto.response.AnalyzeProcessResponse;
import com.juno.blueprint_api.dto.response.AnalysisStatus;
import org.springframework.stereotype.Service;

@Service
public class ProcessAnalysisService {

    public AnalyzeProcessResponse analyze(AnalyzeProcessRequest request) {
        return new AnalyzeProcessResponse(request.title(), request.type(), AnalysisStatus.COMPLETED,
                request.description(), java.util.List.of(), java.util.List.of());
    }
}
