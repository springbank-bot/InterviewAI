package com.jtlee.interview_ai.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.jtlee.interview_ai.dto.ResumeRequest;
import com.jtlee.interview_ai.entity.Resume;
import com.jtlee.interview_ai.mapper.ResumeMapper;
import org.jspecify.annotations.NonNull;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ResumeService {

    private final ResumeMapper resumeMapper;

    public ResumeService(ResumeMapper resumeMapper) {
        this.resumeMapper = resumeMapper;
    }

    public List<Resume> listByUserId(Long userId) {
        return resumeMapper.selectList(
                new LambdaQueryWrapper<Resume>()
                        .eq(Resume::getUserId, userId)
                        .orderByDesc(Resume::getCreatedAt)
        );
    }

    public Resume create(
            Long userId,
            @NonNull ResumeRequest request
    ) {
        Resume resume = new Resume();

        resume.setUserId(userId);
        resume.setTitle(request.getTitle());
        resume.setEducation(request.getEducation());
        resume.setMajor(request.getMajor());
        resume.setSchool(request.getSchool());
        resume.setGraduationYear(request.getGraduationYear());
        resume.setSkills(request.getSkills());
        resume.setWorkExperience(
                request.getWorkExperience()
        );
        resume.setProjectExperience(
                request.getProjectExperience()
        );
        resume.setResumeText(request.getResumeText());

        LocalDateTime now = LocalDateTime.now();
        resume.setCreatedAt(now);
        resume.setUpdatedAt(now);

        resumeMapper.insert(resume);

        return resume;
    }

    public Resume getOwnedResume(
            Long userId,
            Long resumeId
    ) {
        return resumeMapper.selectOne(
                new LambdaQueryWrapper<Resume>()
                        .eq(Resume::getId, resumeId)
                        .eq(Resume::getUserId, userId)
        );
    }

    public Resume update(
            Long userId,
            Long resumeId,
            ResumeRequest request
    ) {
        Resume resume = getOwnedResume(userId, resumeId);

        if (resume == null) {
            return null;
        }

        resume.setTitle(request.getTitle());
        resume.setEducation(request.getEducation());
        resume.setMajor(request.getMajor());
        resume.setSchool(request.getSchool());
        resume.setGraduationYear(request.getGraduationYear());
        resume.setSkills(request.getSkills());
        resume.setWorkExperience(
                request.getWorkExperience()
        );
        resume.setProjectExperience(
                request.getProjectExperience()
        );
        resume.setResumeText(request.getResumeText());
        resume.setUpdatedAt(LocalDateTime.now());

        resumeMapper.updateById(resume);

        return resume;
    }

    public boolean delete(
            Long userId,
            Long resumeId
    ) {
        Resume resume = getOwnedResume(userId, resumeId);

        if (resume == null) {
            return false;
        }

        resumeMapper.deleteById(resumeId);
        return true;
    }
}
