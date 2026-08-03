package com.juno.blueprint_api.dto.request;

import jakarta.validation.constraints.NotBlank;

public record AnalyzeProcessRequest(

        @NotBlank(message = "Description is required")
        String description
) {
}
