package com.juno.blueprint_api.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AnalyzeProcessRequest(
        @NotBlank(message = "Title is required")
        @Size(max = 120, message = "Title must have at most 120 characters") String title,
        @NotBlank(message = "Description is required")
        @Size(min = 20, max = 5000, message = "Description must have between 20 and 5000 characters") String description,
        @NotBlank(message = "Type is required") String type
) {
}
