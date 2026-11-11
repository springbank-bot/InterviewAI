package com.jtlee.interview_ai.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record AiQuestionGenerationResult(
        @NotNull @Size(min = 1, max = 5)
        List<@NotNull @Valid AiGeneratedQuestion> questions
) {
}
