package com.juno.blueprint_api.controller;

import com.juno.blueprint_api.dto.request.AnalyzeProcessRequest;
import com.juno.blueprint_api.dto.response.AnalyzeProcessResponse;
import com.juno.blueprint_api.service.ProcessAnalysisService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;
import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/processes")
public class ProcesAnalysisController {

    private final ProcessAnalysisService processAnalysisService;

    public ProcesAnalysisController(ProcessAnalysisService processAnalysisService) {
        this.processAnalysisService = processAnalysisService;
    }

    @PostMapping
    @Operation(summary = "Analyze a process",
            description = "Creates an analysis using the configured language model or local rules.")
    @ApiResponse(responseCode = "201", description = "Analysis created")
    @ApiResponse(responseCode = "400", description = "Invalid request")
    public ResponseEntity<AnalyzeProcessResponse> analyze(
            @Valid @RequestBody AnalyzeProcessRequest request, HttpServletRequest servletRequest) {
        AnalyzeProcessResponse response = processAnalysisService.analyze(request);

        URI location = UriComponentsBuilder.fromPath(servletRequest.getRequestURI())
                .pathSegment(response.id().toString())
                .build(true)
                .toUri();
        return ResponseEntity.created(location).body(response);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get an analysis by ID")
    @ApiResponse(responseCode = "200", description = "Analysis found")
    @ApiResponse(responseCode = "400", description = "Invalid analysis ID")
    @ApiResponse(responseCode = "404", description = "Analysis not found")
    public ResponseEntity<AnalyzeProcessResponse> findById(@PathVariable UUID id) {
        return ResponseEntity.ok(processAnalysisService.findById(id));
    }
}
