package com.jtlee.interview_ai.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class InterviewCreateRequest {

    private Long resumeId;

    @NotBlank(message = "岗位不能为空")
    @Size(max = 50, message = "岗位名称不能超过50个字符")
    private String jobType;

    @NotBlank(message = "难度不能为空")
    @Pattern(
            regexp = "EASY|MEDIUM|HARD",
            message = "难度只能是EASY、MEDIUM或HARD"
    )
    private String difficulty;

    @NotBlank(message = "面试模式不能为空")
    @Pattern(
            regexp = "QUESTION_BANK|AI",
            message = "面试模式只能是QUESTION_BANK或AI"
    )
    private String mode;

    @Min(value = 1, message = "题目数量不能少于1")
    @Max(value = 20, message = "题目数量不能超过20")
    @NotNull(message = "题目数量不能为空")
    private Integer totalQuestions;

    public Long getResumeId() {
        return resumeId;
    }

    public void setResumeId(Long resumeId) {
        this.resumeId = resumeId;
    }

    public String getJobType() {
        return jobType;
    }

    public void setJobType(String jobType) {
        this.jobType = jobType;
    }

    public String getDifficulty() {
        return difficulty;
    }

    public void setDifficulty(String difficulty) {
        this.difficulty = difficulty;
    }

    public String getMode() {
        return mode;
    }

    public void setMode(String mode) {
        this.mode = mode;
    }

    public Integer getTotalQuestions() {
        return totalQuestions;
    }

    public void setTotalQuestions(Integer totalQuestions) {
        this.totalQuestions = totalQuestions;
    }
}
