package com.jtlee.interview_ai.controller;

import com.jtlee.interview_ai.entity.Answer;
import com.jtlee.interview_ai.service.AnswerService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AnswerControllerTests {

    @Mock
    private AnswerService answerService;

    @Test
    void listReturnsAnswersForOwnedInterview() {
        Answer answer = new Answer();
        answer.setId(3L);
        answer.setInterviewId(6L);
        answer.setInterviewQuestionId(8L);
        answer.setUserId(9L);
        answer.setAnswerContent("这是已提交的完整答案。");
        when(answerService.listByInterview(6L, 9L))
                .thenReturn(List.of(answer));

        AnswerController controller = new AnswerController(answerService);
        ResponseEntity<Map<String, Object>> response = controller.list(6L, 9L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(200, response.getBody().get("code"));
        assertEquals(List.of(answer), response.getBody().get("data"));
    }

    @Test
    void listReturnsNotFoundForUnownedInterview() {
        when(answerService.listByInterview(6L, 9L)).thenReturn(null);

        AnswerController controller = new AnswerController(answerService);
        ResponseEntity<Map<String, Object>> response = controller.list(6L, 9L);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertEquals(404, response.getBody().get("code"));
        assertEquals("面试不存在或不属于当前用户", response.getBody().get("message"));
    }
}
