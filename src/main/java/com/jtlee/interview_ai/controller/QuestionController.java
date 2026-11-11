package com.jtlee.interview_ai.controller;

import com.jtlee.interview_ai.dto.QuestionCreateRequest;
import com.jtlee.interview_ai.dto.QuestionUpdateRequest;
import com.jtlee.interview_ai.entity.Question;
import com.jtlee.interview_ai.service.QuestionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/questions")
public class QuestionController {

    private final QuestionService questionService;

    public QuestionController(QuestionService questionService) {
        this.questionService = questionService;
    }

    @GetMapping
    public Map<String, Object> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String jobType,
            @RequestParam(required = false) String difficulty
    ) {
        List<Question> questions =
                questionService.listEnabledQuestions(
                        keyword, jobType, difficulty);

        return Map.of(
                "code", 200,
                "message", "查询成功",
                "data", questions
        );
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> create(
            @Valid @RequestBody QuestionCreateRequest request
    ) {
        Question question = questionService.createQuestion(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(
                Map.of(
                        "code", 201,
                        "message", "题目新增成功",
                        "data", question
                )
        );
    }

    @PutMapping("/{id}")
    public ResponseEntity<Map<String, Object>> update(
            @PathVariable Long id,
            @Valid @RequestBody QuestionUpdateRequest request
    ) {
        Question question =
                questionService.updateQuestion(id, request);

        if (question == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(
                    Map.of(
                            "code", 404,
                            "message", "题目不存在"
                    )
            );
        }

        return ResponseEntity.ok(
                Map.of(
                        "code", 200,
                        "message", "题目修改成功",
                        "data", question
                )
        );
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> delete(
            @PathVariable Long id
    ) {
        Question question =
                questionService.changeQuestionStatus(id, 0);

        if (question == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(
                    Map.of(
                            "code", 404,
                            "message", "题目不存在"
                    )
            );
        }

        return ResponseEntity.ok(
                Map.of(
                        "code", 200,
                        "message", "题目已停用",
                        "data", question
                )
        );
    }

    @PatchMapping("/{id}/restore")
    public ResponseEntity<Map<String, Object>> restore(
            @PathVariable Long id
    ) {
        Question question =
                questionService.changeQuestionStatus(id, 1);

        if (question == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(
                    Map.of(
                            "code", 404,
                            "message", "题目不存在"
                    )
            );
        }

        return ResponseEntity.ok(
                Map.of(
                        "code", 200,
                        "message", "题目已恢复",
                        "data", question
                )
        );
    }
}