package com.jtlee.interview_ai.dto;

import com.jtlee.interview_ai.entity.Evaluation;

public record EvaluationGenerationResult(
        Evaluation evaluation,
        boolean created
) {
}