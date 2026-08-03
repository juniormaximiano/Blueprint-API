package com.juno.blueprint_api.controller;

import com.juno.blueprint_api.dto.request.AnalyzeProcessRequest;
import com.juno.blueprint_api.dto.response.AnalyzeProcessResponse;
import com.juno.blueprint_api.service.ProcessAnalysisService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/processes")
public class ProcesAnalysisController {

    private final ProcessAnalysisService processAnalysisService;

    public ProcesAnalysisController(ProcessAnalysisService processAnalysisService) {
        this.processAnalysisService = processAnalysisService;
    }

    @PostMapping
    public ResponseEntity<AnalyzeProcessResponse> analyze(@Valid @RequestBody AnalyzeProcessRequest request) {
        AnalyzeProcessResponse response = processAnalysisService.analyze(request);

        return ResponseEntity.ok(response);
    }
}
