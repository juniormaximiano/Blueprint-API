package com.juno.blueprint_api.dto.response;

import java.util.List;
import java.util.UUID;

public record AnalyzeProcessResponse(
        UUID id,
        String title,
        String type,
        AnalysisStatus status,
        AnalysisSource analysisSource,
        String summary,
        List<String> attentionPoints,
        List<String> recommendations
) {
    public AnalyzeProcessResponse {
        // Stored analyses created before this field used the local rules.
        if (analysisSource == null) {
            analysisSource = AnalysisSource.LOCAL;
        }
    }
}
