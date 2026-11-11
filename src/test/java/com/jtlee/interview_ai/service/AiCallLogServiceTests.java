package com.jtlee.interview_ai.service;

import com.jtlee.interview_ai.entity.AiCallLog;
import com.jtlee.interview_ai.mapper.AiCallLogMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AiCallLogServiceTests {
    @Test void recordsSuccessfulCallWithoutSensitiveRequestContent() {
        AiCallLogMapper mapper = mock(AiCallLogMapper.class);
        AiCallLogService service = new AiCallLogService(mapper);
        service.success(new AiCallLogService.Context(9L, 6L, "EVALUATION"), "deepseek-test",
                new AiCallLogService.Usage(100, 50, 150), 321);
        ArgumentCaptor<AiCallLog> saved = ArgumentCaptor.forClass(AiCallLog.class);
        verify(mapper).insert(saved.capture());
        assertEquals("SUCCESS", saved.getValue().getStatus());
        assertEquals(150, saved.getValue().getTotalTokens());
        assertEquals(321, saved.getValue().getDurationMs());
        assertNull(saved.getValue().getErrorMessage());
    }

    @Test void loggingFailureDoesNotBreakAiRequestAndTruncatesError() {
        AiCallLogMapper mapper = mock(AiCallLogMapper.class);
        when(mapper.insert(any(AiCallLog.class))).thenThrow(new RuntimeException("database unavailable"));
        AiCallLogService service = new AiCallLogService(mapper);
        assertDoesNotThrow(() -> service.failure(new AiCallLogService.Context(1L, 2L, "QUESTION_GENERATION"),
                "model", 12, "x".repeat(1200)));
        ArgumentCaptor<AiCallLog> saved = ArgumentCaptor.forClass(AiCallLog.class);
        verify(mapper).insert(saved.capture());
        assertEquals(1000, saved.getValue().getErrorMessage().length());
    }
}
