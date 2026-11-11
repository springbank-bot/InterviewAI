package com.jtlee.interview_ai.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.jtlee.interview_ai.dto.QuestionCreateRequest;
import com.jtlee.interview_ai.entity.Question;
import com.jtlee.interview_ai.mapper.QuestionMapper;
import org.springframework.stereotype.Service;
import com.jtlee.interview_ai.dto.QuestionUpdateRequest;

import java.util.List;

@Service
public class QuestionService {

    private final QuestionMapper questionMapper;

    public QuestionService(QuestionMapper questionMapper) {
        this.questionMapper = questionMapper;
    }

    public List<Question> listEnabledQuestions(
            String keyword,
            String jobType,
            String difficulty
    ) {
        LambdaQueryWrapper<Question> wrapper =
                new LambdaQueryWrapper<>();

        wrapper.eq(Question::getStatus, 1);

        if (keyword != null && !keyword.isBlank()) {
            String searchText = keyword.trim();
            wrapper.and(group -> group
                    .like(Question::getTitle, searchText)
                    .or()
                    .like(Question::getContent, searchText)
                    .or()
                    .like(Question::getKeywords, searchText));
        }

        if (jobType != null && !jobType.isBlank()) {
            wrapper.eq(Question::getJobType, jobType.trim());
        }

        if (difficulty != null && !difficulty.isBlank()) {
            wrapper.eq(Question::getDifficulty, difficulty.trim());
        }

        wrapper.orderByDesc(Question::getCreatedAt);

        return questionMapper.selectList(wrapper);
    }

    public Question createQuestion(QuestionCreateRequest request) {
        Question question = new Question();

        question.setTitle(request.getTitle());
        question.setContent(request.getContent());
        question.setCategory(request.getCategory());
        question.setJobType(request.getJobType());
        question.setDifficulty(request.getDifficulty());
        question.setReferenceAnswer(request.getReferenceAnswer());
        question.setKeywords(request.getKeywords());
        question.setSource("ADMIN");
        question.setStatus(1);

        questionMapper.insert(question);

        return question;
    }

    public Question updateQuestion(
            Long id,
            QuestionUpdateRequest request
    ) {
        Question question = questionMapper.selectById(id);

        if (question == null) {
            return null;
        }

        question.setTitle(request.getTitle());
        question.setContent(request.getContent());
        question.setCategory(request.getCategory());
        question.setJobType(request.getJobType());
        question.setDifficulty(request.getDifficulty());
        question.setReferenceAnswer(request.getReferenceAnswer());
        question.setKeywords(request.getKeywords());

        questionMapper.updateById(question);

        return question;
    }

    public Question changeQuestionStatus(Long id, Integer status) {
        Question question = questionMapper.selectById(id);

        if (question == null) {
            return null;
        }

        question.setStatus(status);
        questionMapper.updateById(question);

        return question;
    }
}