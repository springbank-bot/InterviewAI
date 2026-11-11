package com.jtlee.interview_ai.controller;

import com.jtlee.interview_ai.dto.InterviewCreateRequest;
import com.jtlee.interview_ai.dto.InterviewQuestionResponse;
import com.jtlee.interview_ai.entity.Interview;
import com.jtlee.interview_ai.service.InterviewService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.jtlee.interview_ai.entity.InterviewQuestion;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/interviews")
public class InterviewController {

    private final InterviewService interviewService;

    public InterviewController(
            InterviewService interviewService
    ) {
        this.interviewService = interviewService;
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> create(
            @RequestAttribute Long userId,
            @Valid @RequestBody InterviewCreateRequest request
    ) {
        Interview interview =
                interviewService.create(userId, request);

        if (interview == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(
                    Map.of(
                            "code", 404,
                            "message", "简历不存在或不属于当前用户"
                    )
            );
        }

        return ResponseEntity.status(HttpStatus.CREATED).body(
                Map.of(
                        "code", 201,
                        "message", "面试创建成功",
                        "data", interview
                )
        );
    }

    @GetMapping
    public Map<String, Object> list(
            @RequestAttribute Long userId
    ) {
        List<Interview> interviews =
                interviewService.listByUserId(userId);

        return Map.of(
                "code", 200,
                "message", "查询成功",
                "data", interviews
        );
    }

    @PostMapping("/practice")
    public ResponseEntity<Map<String, Object>> practice(@RequestAttribute Long userId) {
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("code", 201,
                "message", "模拟面试已开始", "data", interviewService.practice(userId)));
    }

    @GetMapping("/{interviewId}")
    public ResponseEntity<Map<String, Object>> detail(
            @PathVariable Long interviewId,
            @RequestAttribute Long userId
    ) {
        Interview interview =
                interviewService.getOwnedInterview(interviewId, userId);

        if (interview == null) {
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
                        "message", "面试详情查询成功",
                        "data", interview
                )
        );
    }

    @GetMapping("/{interviewId}/questions")
    public ResponseEntity<Map<String, Object>> listQuestions(
            @PathVariable Long interviewId,
            @RequestAttribute Long userId
    ) {
        List<InterviewQuestion> questions =
                interviewService.listQuestions(interviewId, userId);

        if (questions == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(
                    Map.of(
                            "code", 404,
                            "message", "面试不存在或不属于当前用户"
                    )
            );
        }

        List<InterviewQuestionResponse> response = questions.stream()
                .map(InterviewQuestionResponse::from)
                .toList();

        return ResponseEntity.ok(
                Map.of(
                        "code", 200,
                        "message", "面试题目查询成功",
                        "data", response
                )
        );
    }

    @PostMapping("/{id}/start")
    public ResponseEntity<Map<String, Object>> start(
            @PathVariable Long id,
            @RequestAttribute Long userId
    ) {
        Interview interview = interviewService.start(id, userId);
        return ResponseEntity.ok(Map.of(
                "code", 200,
                "message", "面试开始成功",
                "data", interview
        ));
    }

    @PostMapping("/{id}/finish")
    public ResponseEntity<Map<String, Object>> finish(
            @PathVariable Long id,
            @RequestAttribute Long userId
    ) {
        Interview interview = interviewService.finish(id, userId);

        if (interview == null) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(
                    Map.of(
                            "code", 400,
                            "message", "面试不存在、状态不正确或仍有题目未回答"
                    )
            );
        }

        return ResponseEntity.ok(
                Map.of(
                        "code", 200,
                        "message", "面试完成",
                        "data", interview
                )
        );
    }
}
