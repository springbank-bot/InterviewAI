package com.jtlee.interview_ai.controller;

import com.jtlee.interview_ai.dto.ResumeRequest;
import com.jtlee.interview_ai.entity.Resume;
import com.jtlee.interview_ai.service.ResumeService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/resumes")
public class ResumeController {

    private final ResumeService resumeService;

    public ResumeController(ResumeService resumeService) {
        this.resumeService = resumeService;
    }

    @GetMapping
    public Map<String, Object> list(
            @RequestAttribute Long userId
    ) {
        List<Resume> resumes =
                resumeService.listByUserId(userId);

        return Map.of(
                "code", 200,
                "message", "查询成功",
                "data", resumes
        );
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> create(
            @RequestAttribute Long userId,
            @Valid @RequestBody ResumeRequest request
    ) {
        Resume resume =
                resumeService.create(userId, request);

        return ResponseEntity.status(HttpStatus.CREATED).body(
                Map.of(
                        "code", 201,
                        "message", "简历创建成功",
                        "data", resume
                )
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> detail(
            @RequestAttribute Long userId,
            @PathVariable Long id
    ) {
        Resume resume =
                resumeService.getOwnedResume(userId, id);

        if (resume == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(
                    Map.of(
                            "code", 404,
                            "message", "简历不存在"
                    )
            );
        }

        return ResponseEntity.ok(
                Map.of(
                        "code", 200,
                        "message", "查询成功",
                        "data", resume
                )
        );
    }

    @PutMapping("/{id}")
    public ResponseEntity<Map<String, Object>> update(
            @RequestAttribute Long userId,
            @PathVariable Long id,
            @Valid @RequestBody ResumeRequest request
    ) {
        Resume resume =
                resumeService.update(userId, id, request);

        if (resume == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(
                    Map.of(
                            "code", 404,
                            "message", "简历不存在"
                    )
            );
        }

        return ResponseEntity.ok(
                Map.of(
                        "code", 200,
                        "message", "简历修改成功",
                        "data", resume
                )
        );
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> delete(
            @RequestAttribute Long userId,
            @PathVariable Long id
    ) {
        boolean deleted =
                resumeService.delete(userId, id);

        if (!deleted) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(
                    Map.of(
                            "code", 404,
                            "message", "简历不存在"
                    )
            );
        }

        return ResponseEntity.ok(
                Map.of(
                        "code", 200,
                        "message", "简历删除成功"
                )
        );
    }
}