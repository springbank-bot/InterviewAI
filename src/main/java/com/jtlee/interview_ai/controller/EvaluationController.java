package com.jtlee.interview_ai.controller;

import com.jtlee.interview_ai.entity.Evaluation;
import com.jtlee.interview_ai.service.EvaluationService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.jtlee.interview_ai.dto.EvaluationGenerationResult;

import java.util.Map;

@RestController
@RequestMapping("/api/interviews")
public class EvaluationController {

    private final EvaluationService evaluationService;

    public EvaluationController(EvaluationService evaluationService) {
        this.evaluationService = evaluationService;
    }

    @PostMapping("/{interviewId}/evaluation")
    public ResponseEntity<Map<String, Object>> generate(
            @PathVariable Long interviewId,
            @RequestAttribute Long userId
    ) {
        EvaluationGenerationResult result =
                evaluationService.generate(interviewId, userId);

        HttpStatus status = result.created()
                ? HttpStatus.CREATED
                : HttpStatus.OK;

        String message = result.created()
                ? "评估生成成功"
                : "评估已存在，返回已有报告";

        return ResponseEntity.status(status).body(
                Map.of(
                        "code", status.value(),
                        "message", message,
                        "data", result.evaluation()
                )
        );
    }

    @GetMapping("/{interviewId}/evaluation")
    public ResponseEntity<Map<String, Object>> get(
            @PathVariable Long interviewId,
            @RequestAttribute Long userId
    ) {
        Evaluation evaluation =
                evaluationService.getByInterviewId(interviewId, userId);

        return ResponseEntity.ok(
                Map.of(
                        "code", 200,
                        "message", "评估查询成功",
                        "data", evaluation
                )
        );
    }
}