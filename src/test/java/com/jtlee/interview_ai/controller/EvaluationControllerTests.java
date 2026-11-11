package com.jtlee.interview_ai.controller;

import com.jtlee.interview_ai.dto.EvaluationGenerationResult;
import com.jtlee.interview_ai.entity.Evaluation;
import com.jtlee.interview_ai.service.EvaluationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EvaluationControllerTests {

    @Mock
    private EvaluationService evaluationService;

    @Test
    void generateReturnsCreatedForNewEvaluation() {
        Evaluation evaluation = createEvaluation();

        when(evaluationService.generate(6L, 9L))
                .thenReturn(
                        new EvaluationGenerationResult(evaluation, true)
                );

        EvaluationController controller =
                new EvaluationController(evaluationService);

        ResponseEntity<Map<String, Object>> response =
                controller.generate(6L, 9L);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals(201, response.getBody().get("code"));
        assertEquals(
                "评估生成成功",
                response.getBody().get("message")
        );
        assertEquals(evaluation, response.getBody().get("data"));
    }

    @Test
    void generateReturnsOkForExistingEvaluation() {
        Evaluation evaluation = createEvaluation();

        when(evaluationService.generate(6L, 9L))
                .thenReturn(
                        new EvaluationGenerationResult(evaluation, false)
                );

        EvaluationController controller =
                new EvaluationController(evaluationService);

        ResponseEntity<Map<String, Object>> response =
                controller.generate(6L, 9L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(200, response.getBody().get("code"));
        assertEquals(
                "评估已存在，返回已有报告",
                response.getBody().get("message")
        );
        assertEquals(evaluation, response.getBody().get("data"));
    }

    private Evaluation createEvaluation() {
        Evaluation evaluation = new Evaluation();
        evaluation.setId(3L);
        evaluation.setInterviewId(6L);
        evaluation.setUserId(9L);
        return evaluation;
    }
}