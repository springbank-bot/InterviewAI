package com.jtlee.interview_ai.controller;

import com.jtlee.interview_ai.entity.Question;
import com.jtlee.interview_ai.service.QuestionService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class QuestionControllerTests {

    @Mock
    private QuestionService questionService;

    @Test
    void forwardsAllSearchConditionsAndReturnsResults() {
        List<Question> expected = List.of(new Question());
        when(questionService.listEnabledQuestions("JVM", "Java", "MEDIUM"))
                .thenReturn(expected);

        Map<String, Object> response = new QuestionController(questionService)
                .list("JVM", "Java", "MEDIUM");

        verify(questionService).listEnabledQuestions("JVM", "Java", "MEDIUM");
        assertEquals(200, response.get("code"));
        assertEquals("查询成功", response.get("message"));
        assertEquals(expected, response.get("data"));
    }
}
