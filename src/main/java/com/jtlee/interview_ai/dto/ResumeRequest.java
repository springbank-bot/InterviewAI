package com.jtlee.interview_ai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;

public class ResumeRequest {

    @NotBlank(message = "简历名称不能为空")
    @Size(max = 100, message = "简历名称不能超过100个字符")
    private String title;

    @Size(max = 50, message = "学历不能超过50个字符")
    private String education;

    @Size(max = 50, message = "专业不能超过50个字符")
    private String major;

    @Size(max = 100, message = "学校名称不能超过100个字符")
    private String school;
    @Min(value = 1900, message = "毕业年份不能早于1900年")
    @Max(value = 2100, message = "毕业年份不能晚于2100年")
    private Integer graduationYear;

    public String getSchool() { return school; }
    public void setSchool(String school) { this.school = school; }
    public Integer getGraduationYear() { return graduationYear; }
    public void setGraduationYear(Integer graduationYear) { this.graduationYear = graduationYear; }

    private String skills;
    private String workExperience;
    private String projectExperience;
    private String resumeText;

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getEducation() {
        return education;
    }

    public void setEducation(String education) {
        this.education = education;
    }

    public String getMajor() {
        return major;
    }

    public void setMajor(String major) {
        this.major = major;
    }

    public String getSkills() {
        return skills;
    }

    public void setSkills(String skills) {
        this.skills = skills;
    }

    public String getWorkExperience() {
        return workExperience;
    }

    public void setWorkExperience(String workExperience) {
        this.workExperience = workExperience;
    }

    public String getProjectExperience() {
        return projectExperience;
    }

    public void setProjectExperience(String projectExperience) {
        this.projectExperience = projectExperience;
    }

    public String getResumeText() {
        return resumeText;
    }

    public void setResumeText(String resumeText) {
        this.resumeText = resumeText;
    }
}
