package com.juno.blueprint_api.dto.request;

import jakarta.validation.constraints.NotBlank;

public record AnalyzeProcessRequest(
        String title,
        @NotBlank(message = "Description is required") String description,
        String type
) {
}
