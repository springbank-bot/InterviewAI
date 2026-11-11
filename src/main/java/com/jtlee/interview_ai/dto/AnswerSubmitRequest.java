package com.jtlee.interview_ai.dto;

import jakarta.validation.constraints.NotBlank;

public class AnswerSubmitRequest {

    @NotBlank(message = "答案内容不能为空")
    private String answerContent;

    private Integer answerTime;

    public String getAnswerContent() {
        return answerContent;
    }

    public void setAnswerContent(String answerContent) {
        this.answerContent = answerContent;
    }

    public Integer getAnswerTime() {
        return answerTime;
    }

    public void setAnswerTime(Integer answerTime) {
        this.answerTime = answerTime;
    }
}