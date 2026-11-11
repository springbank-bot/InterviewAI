package com.jtlee.interview_ai.controller;

import com.jtlee.interview_ai.service.AiCallLogService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/ai-calls")
public class AiCallLogController {
    private final AiCallLogService service;
    public AiCallLogController(AiCallLogService service) { this.service = service; }

    @GetMapping("/summary")
    public Map<String, Object> summary() {
        return Map.of("code", 200, "message", "查询成功", "data", service.summary());
    }

    @GetMapping
    public Map<String, Object> recent(@RequestParam(defaultValue = "50") int limit) {
        return Map.of("code", 200, "message", "查询成功", "data", service.recent(limit));
    }
}
