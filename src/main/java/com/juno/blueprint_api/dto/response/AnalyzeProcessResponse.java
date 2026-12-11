package com.juno.blueprint_api.dto.response;

import java.util.List;
import java.util.UUID;

public record AnalyzeProcessResponse(
        UUID id,
        String title,
        String type,
        AnalysisStatus status,
        String summary,
        List<String> attentionPoints,
        List<String> recommendations
) {
}
