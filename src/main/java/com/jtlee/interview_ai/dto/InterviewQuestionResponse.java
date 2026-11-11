package com.jtlee.interview_ai.dto;

import com.jtlee.interview_ai.entity.InterviewQuestion;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record InterviewQuestionResponse(
        Long id,
        Long interviewId,
        Long questionId,
        Integer questionOrder,
        String questionContent,
        String questionType,
        BigDecimal score,
        String status,
        LocalDateTime createdAt
) {
    public static InterviewQuestionResponse from(InterviewQuestion question) {
        return new InterviewQuestionResponse(
                question.getId(),
                question.getInterviewId(),
                question.getQuestionId(),
                question.getQuestionOrder(),
                question.getQuestionContent(),
                question.getQuestionType(),
                question.getScore(),
                question.getStatus(),
                question.getCreatedAt()
        );
    }
}
