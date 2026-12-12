package com.juno.blueprint_api.repository;

import com.juno.blueprint_api.dto.response.AnalyzeProcessResponse;

import java.util.Optional;
import java.util.UUID;

public interface AnalysisRepository {
    void save(AnalyzeProcessResponse analysis);

    Optional<AnalyzeProcessResponse> findById(UUID id);
}
