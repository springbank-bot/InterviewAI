package com.jtlee.interview_ai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AiGeneratedQuestion(
        @NotBlank @Size(max = 2000) String content,
        @NotBlank @Size(max = 100) String category,
        @NotBlank @Size(max = 4000) String referenceAnswer,
        @NotBlank @Size(max = 500) String keywords
) {
}
