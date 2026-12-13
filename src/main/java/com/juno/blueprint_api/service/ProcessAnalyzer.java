package com.juno.blueprint_api.service;

import com.juno.blueprint_api.dto.request.AnalyzeProcessRequest;
import com.juno.blueprint_api.dto.response.AnalysisSource;

import java.util.List;
import java.util.Objects;

public interface ProcessAnalyzer {
    Result analyze(AnalyzeProcessRequest request);

    record Result(AnalysisSource source, String summary, List<String> attentionPoints, List<String> recommendations) {
        public Result {
            Objects.requireNonNull(source);
            if (summary == null || summary.isBlank()) {
                throw new IllegalArgumentException("An analysis summary is required");
            }
            attentionPoints = List.copyOf(attentionPoints);
            recommendations = List.copyOf(recommendations);
        }
    }
}
