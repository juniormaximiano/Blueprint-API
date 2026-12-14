package com.juno.blueprint_api.repository;

import com.juno.blueprint_api.dto.response.AnalyzeProcessResponse;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.json.JsonMapper;

import java.util.Optional;
import java.util.UUID;

@Repository
class JpaAnalysisRepository implements AnalysisRepository {
    private final ProcessAnalysisJpaRepository analyses;
    private final JsonMapper mapper = JsonMapper.builder().build();

    JpaAnalysisRepository(ProcessAnalysisJpaRepository analyses) {
        this.analyses = analyses;
    }

    @Override
    public void save(AnalyzeProcessResponse analysis) {
        analyses.save(new ProcessAnalysisEntity(analysis.id(), mapper.writeValueAsString(analysis)));
    }

    @Override
    public Optional<AnalyzeProcessResponse> findById(UUID id) {
        return analyses.findById(id)
                .map(entity -> mapper.readValue(entity.getResultJson(), AnalyzeProcessResponse.class));
    }
}
