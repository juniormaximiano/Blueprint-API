package com.juno.blueprint_api.dto.response;

import java.util.List;

public record AnalyzeProcessResponse(
        String title,
        String type,
        AnalysisStatus status,
        String summary,
        List<String> attentionPoints,
        List<String> recommendations
) {
}
