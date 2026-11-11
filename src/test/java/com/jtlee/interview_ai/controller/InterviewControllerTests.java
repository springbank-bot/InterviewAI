package com.jtlee.interview_ai.controller;

import com.jtlee.interview_ai.entity.Interview;
import com.jtlee.interview_ai.entity.InterviewQuestion;
import com.jtlee.interview_ai.service.InterviewService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.util.Map;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InterviewControllerTests {

    @Mock
    private InterviewService interviewService;

    @Test
    void detailReturnsInterviewWhenOwnedByUser() {
        Interview interview = new Interview();
        interview.setId(6L);
        interview.setUserId(9L);
        interview.setStatus("FINISHED");
        interview.setTotalQuestions(1);
        interview.setAnsweredQuestions(1);
        interview.setTotalScore(new BigDecimal("90.0"));

        when(interviewService.getOwnedInterview(6L, 9L))
                .thenReturn(interview);

        InterviewController controller =
                new InterviewController(interviewService);

        ResponseEntity<Map<String, Object>> response =
                controller.detail(6L, 9L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(200, response.getBody().get("code"));
        assertEquals("面试详情查询成功",
                response.getBody().get("message"));
        assertEquals(interview, response.getBody().get("data"));
    }

    @Test
    void detailReturnsNotFoundWhenInterviewIsUnavailable() {
        when(interviewService.getOwnedInterview(999999L, 9L))
                .thenReturn(null);

        InterviewController controller =
                new InterviewController(interviewService);

        ResponseEntity<Map<String, Object>> response =
                controller.detail(999999L, 9L);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertEquals(404, response.getBody().get("code"));
        assertEquals(
                "面试不存在或不属于当前用户",
                response.getBody().get("message")
        );
    }

    @Test
    void listQuestionsDoesNotExposeReferenceAnswer() {
        InterviewQuestion question = new InterviewQuestion();
        question.setId(8L);
        question.setInterviewId(6L);
        question.setQuestionContent("公开的面试题");
        question.setReferenceAnswer("不应通过此接口返回");
        question.setKeywords("内部关键词");
        question.setStatus("PENDING");
        when(interviewService.listQuestions(6L, 9L))
                .thenReturn(List.of(question));

        InterviewController controller = new InterviewController(interviewService);
        ResponseEntity<Map<String, Object>> response = controller.listQuestions(6L, 9L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        Object first = ((List<?>) response.getBody().get("data")).get(0);
        assertEquals("公开的面试题",
                ((com.jtlee.interview_ai.dto.InterviewQuestionResponse) first).questionContent());
        String json = tools.jackson.databind.json.JsonMapper.builder().build()
                .writeValueAsString(response.getBody());
        org.junit.jupiter.api.Assertions.assertFalse(json.contains("referenceAnswer"));
        org.junit.jupiter.api.Assertions.assertFalse(json.contains("keywords"));
    }
}
