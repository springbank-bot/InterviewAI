package com.jtlee.interview_ai.service;

import com.jtlee.interview_ai.entity.AiCallLog;
import com.jtlee.interview_ai.mapper.AiCallLogMapper;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;

@Service
public class AiCallLogService {
    private static final Logger logger = LoggerFactory.getLogger(AiCallLogService.class);
    private final AiCallLogMapper mapper;
    public AiCallLogService(AiCallLogMapper mapper) { this.mapper = mapper; }

    public void success(Context context, String model, Usage usage, long durationMs) {
        save(context, model, "SUCCESS", usage, durationMs, null);
    }

    public void failure(Context context, String model, long durationMs, String error) {
        save(context, model, "FAILED", null, durationMs, error);
    }

    public Map<String, Object> summary() { return mapper.selectSummary(); }

    public List<AiCallLog> recent(int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 100));
        return mapper.selectList(new LambdaQueryWrapper<AiCallLog>()
                .orderByDesc(AiCallLog::getCreatedAt).last("LIMIT " + safeLimit));
    }

    private void save(Context context, String model, String status, Usage usage, long durationMs, String error) {
        AiCallLog log = new AiCallLog();
        log.setUserId(context.userId());
        log.setInterviewId(context.interviewId());
        log.setOperation(context.operation());
        log.setModel(model);
        log.setStatus(status);
        if (usage != null) {
            log.setPromptTokens(usage.promptTokens());
            log.setCompletionTokens(usage.completionTokens());
            log.setTotalTokens(usage.totalTokens());
        }
        log.setDurationMs(durationMs);
        log.setErrorMessage(error == null ? null : truncate(error));
        log.setCreatedAt(LocalDateTime.now());
        try { mapper.insert(log); } catch (RuntimeException exception) {
            // Logging must never turn a successful user operation into a failure.
            logger.warn("AI call log could not be persisted: operation={}, status={}",
                    context.operation(), status, exception);
        }
    }

    private String truncate(String value) { return value.length() <= 1000 ? value : value.substring(0, 1000); }
    public record Context(Long userId, Long interviewId, String operation) { }
    public record Usage(Integer promptTokens, Integer completionTokens, Integer totalTokens) { }
}
