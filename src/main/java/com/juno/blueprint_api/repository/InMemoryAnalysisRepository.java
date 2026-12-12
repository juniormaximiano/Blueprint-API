package com.juno.blueprint_api.repository;

import com.juno.blueprint_api.dto.response.AnalyzeProcessResponse;
import org.springframework.stereotype.Repository;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class InMemoryAnalysisRepository implements AnalysisRepository {
    private final Map<UUID, AnalyzeProcessResponse> analyses = new ConcurrentHashMap<>();

    @Override
    public void save(AnalyzeProcessResponse analysis) {
        analyses.put(analysis.id(), analysis);
    }

    @Override
    public Optional<AnalyzeProcessResponse> findById(UUID id) {
        return Optional.ofNullable(analyses.get(id));
    }
}
