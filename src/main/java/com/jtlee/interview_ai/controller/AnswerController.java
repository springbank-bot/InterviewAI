package com.jtlee.interview_ai.controller;

import com.jtlee.interview_ai.dto.AnswerSubmitRequest;
import com.jtlee.interview_ai.entity.Answer;
import com.jtlee.interview_ai.service.AnswerService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.List;

@RestController
@RequestMapping("/api/interviews")
public class AnswerController {

    private final AnswerService answerService;

    public AnswerController(AnswerService answerService) {
        this.answerService = answerService;
    }

    @GetMapping("/{interviewId}/answers")
    public ResponseEntity<Map<String, Object>> list(
            @PathVariable Long interviewId,
            @RequestAttribute Long userId
    ) {
        List<Answer> answers = answerService.listByInterview(
                interviewId,
                userId
        );

        if (answers == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(
                    Map.of(
                            "code", 404,
                            "message", "面试不存在或不属于当前用户"
                    )
            );
        }

        return ResponseEntity.ok(
                Map.of(
                        "code", 200,
                        "message", "历史答案查询成功",
                        "data", answers
                )
        );
    }

    @PostMapping("/{interviewId}/questions/{interviewQuestionId}/answer")
    public ResponseEntity<Map<String, Object>> submit(
            @PathVariable Long interviewId,
            @PathVariable Long interviewQuestionId,
            @RequestAttribute Long userId,
            @Valid @RequestBody AnswerSubmitRequest request
    ) {
        Answer answer = answerService.submit(
                interviewId,
                interviewQuestionId,
                userId,
                request
        );

        if (answer == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(
                    Map.of(
                            "code", 404,
                            "message", "面试不存在、题目不属于该面试或题目已回答"
                    )
            );
        }

        return ResponseEntity.status(HttpStatus.CREATED).body(
                Map.of(
                        "code", 201,
                        "message", "答案提交成功",
                        "data", answer
                )
        );
    }
}
