package com.jtlee.interview_ai.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.jtlee.interview_ai.dto.AiGeneratedQuestion;
import com.jtlee.interview_ai.dto.InterviewCreateRequest;
import com.jtlee.interview_ai.entity.Interview;
import com.jtlee.interview_ai.entity.InterviewQuestion;
import com.jtlee.interview_ai.entity.Question;
import com.jtlee.interview_ai.entity.Resume;
import com.jtlee.interview_ai.mapper.InterviewMapper;
import com.jtlee.interview_ai.mapper.InterviewQuestionMapper;
import com.jtlee.interview_ai.mapper.QuestionMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

@Service
public class InterviewService {

    private final InterviewMapper interviewMapper;
    private final ResumeService resumeService;
    private final QuestionMapper questionMapper;
    private final InterviewQuestionMapper interviewQuestionMapper;
    private final AiQuestionGenerationService aiQuestionGenerationService;
    private final TransactionTemplate transactionTemplate;

    public InterviewService(
            InterviewMapper interviewMapper,
            ResumeService resumeService,
            QuestionMapper questionMapper,
            InterviewQuestionMapper interviewQuestionMapper,
            AiQuestionGenerationService aiQuestionGenerationService,
            PlatformTransactionManager transactionManager
    ) {
        this.interviewMapper = interviewMapper;
        this.resumeService = resumeService;
        this.questionMapper = questionMapper;
        this.interviewQuestionMapper = interviewQuestionMapper;
        this.aiQuestionGenerationService = aiQuestionGenerationService;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    public Interview create(Long userId, InterviewCreateRequest request) {
        if ("AI".equals(request.getMode()) && request.getTotalQuestions() > 5) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "AI 出题每场最多 5 道题");
        }
        if (request.getResumeId() != null
                && resumeService.getOwnedResume(userId, request.getResumeId()) == null) {
            return null;
        }

        Interview interview = new Interview();
        interview.setUserId(userId);
        interview.setResumeId(request.getResumeId());
        interview.setJobType(request.getJobType());
        interview.setDifficulty(request.getDifficulty());
        interview.setMode(request.getMode());
        interview.setTotalQuestions(request.getTotalQuestions());
        interview.setAnsweredQuestions(0);
        interview.setStatus("CREATED");
        interview.setCreatedAt(LocalDateTime.now());
        interviewMapper.insert(interview);
        return interview;
    }

    public List<Interview> listByUserId(Long userId) {
        return interviewMapper.selectList(new LambdaQueryWrapper<Interview>()
                .eq(Interview::getUserId, userId)
                .orderByDesc(Interview::getCreatedAt));
    }

    public Interview getOwnedInterview(Long interviewId, Long userId) {
        return interviewMapper.selectOne(new LambdaQueryWrapper<Interview>()
                .eq(Interview::getId, interviewId)
                .eq(Interview::getUserId, userId));
    }

    public List<InterviewQuestion> listQuestions(Long interviewId, Long userId) {
        if (getOwnedInterview(interviewId, userId) == null) return null;
        return interviewQuestionMapper.selectList(new LambdaQueryWrapper<InterviewQuestion>()
                .eq(InterviewQuestion::getInterviewId, interviewId)
                .orderByAsc(InterviewQuestion::getQuestionOrder));
    }

    public Interview start(Long interviewId, Long userId) {
        Interview interview = getOwnedInterview(interviewId, userId);
        if (interview == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "面试不存在或不属于当前用户");
        }
        if ("AI".equals(interview.getMode())) return startAiInterview(interviewId, userId);
        if ("QUESTION_BANK".equals(interview.getMode())) return startQuestionBankInterview(interviewId, userId);
        throw new ResponseStatusException(HttpStatus.CONFLICT, "面试模式无效，请重新创建面试");
    }

    private Interview startQuestionBankInterview(Long interviewId, Long userId) {
        return Objects.requireNonNull(transactionTemplate.execute(status -> {
            Interview interview = getLockedInterview(interviewId, userId);
            requireCreated(interview);
            List<Question> questions = questionMapper.selectList(new LambdaQueryWrapper<Question>()
                    .eq(Question::getStatus, 1)
                    .eq(Question::getJobType, interview.getJobType())
                    .eq(Question::getDifficulty, interview.getDifficulty()));

            if (questions.isEmpty()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "当前岗位「" + interview.getJobType() + "」和难度「"
                                + interview.getDifficulty() + "」没有可用题目，请重新创建面试");
            }
            requireQuestionCount(interview, 20);
            Collections.shuffle(questions);
            int total = Math.min(interview.getTotalQuestions(), questions.size());
            interview.setTotalQuestions(total);

            for (int i = 0; i < total; i++) {
                Question question = questions.get(i);
                InterviewQuestion snapshot = baseQuestion(interview.getId(), i + 1);
                snapshot.setQuestionId(question.getId());
                snapshot.setQuestionContent(question.getContent());
                snapshot.setQuestionType("QUESTION_BANK");
                snapshot.setReferenceAnswer(question.getReferenceAnswer());
                snapshot.setKeywords(question.getKeywords());
                interviewQuestionMapper.insert(snapshot);
            }
            markStarted(interview);
            return interview;
        }));
    }

    private Interview startAiInterview(Long interviewId, Long userId) {
        Interview claimed = claimAiGeneration(interviewId, userId);
        try {
            Resume resume = null;
            if (claimed.getResumeId() != null) {
                resume = resumeService.getOwnedResume(userId, claimed.getResumeId());
                if (resume == null) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT,
                            "关联的简历已不存在，请重新创建面试");
                }
            }
            List<AiGeneratedQuestion> questions = aiQuestionGenerationService.generate(claimed, resume);
            return saveAiQuestions(claimed, questions);
        } catch (RuntimeException exception) {
            try {
                markGenerationFailed(interviewId, userId);
            } catch (RuntimeException updateException) {
                exception.addSuppressed(updateException);
            }
            throw exception;
        }
    }

    private Interview claimAiGeneration(Long interviewId, Long userId) {
        return Objects.requireNonNull(transactionTemplate.execute(status -> {
            Interview interview = getLockedInterview(interviewId, userId);
            if (interview == null) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "面试不存在或不属于当前用户");
            }
            if ("GENERATING".equals(interview.getStatus())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "AI 正在生成题目，请勿重复操作");
            }
            if (!"CREATED".equals(interview.getStatus())
                    && !"GENERATION_FAILED".equals(interview.getStatus())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "面试已开始或已完成，请刷新页面");
            }
            requireQuestionCount(interview, 5);
            interview.setStatus("GENERATING");
            interviewMapper.updateById(interview);
            return interview;
        }));
    }

    private Interview saveAiQuestions(Interview claimed, List<AiGeneratedQuestion> questions) {
        return Objects.requireNonNull(transactionTemplate.execute(status -> {
            Interview interview = getLockedInterview(claimed.getId(), claimed.getUserId());
            if (interview == null || !"GENERATING".equals(interview.getStatus())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "面试状态已变化，AI 题目未保存");
            }

            if (interviewQuestionMapper.selectCount(new LambdaQueryWrapper<InterviewQuestion>()
                    .eq(InterviewQuestion::getInterviewId, interview.getId())) > 0) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "面试已有题目，请检查面试状态后重试");
            }
            for (int i = 0; i < questions.size(); i++) {
                AiGeneratedQuestion generated = questions.get(i);
                InterviewQuestion snapshot = baseQuestion(interview.getId(), i + 1);
                snapshot.setQuestionContent(generated.content());
                snapshot.setQuestionType("AI");
                snapshot.setReferenceAnswer(generated.referenceAnswer());
                snapshot.setKeywords(generated.keywords());
                snapshot.setAiModel(aiQuestionGenerationService.getModel());
                interviewQuestionMapper.insert(snapshot);
            }
            markStarted(interview);
            return interview;
        }));
    }

    private InterviewQuestion baseQuestion(Long interviewId, int order) {
        InterviewQuestion question = new InterviewQuestion();
        question.setInterviewId(interviewId);
        question.setQuestionOrder(order);
        question.setStatus("PENDING");
        question.setCreatedAt(LocalDateTime.now());
        return question;
    }

    private void markStarted(Interview interview) {
        interview.setStatus("IN_PROGRESS");
        interview.setStartedAt(LocalDateTime.now());
        interviewMapper.updateById(interview);
    }

    private void markGenerationFailed(Long interviewId, Long userId) {
        transactionTemplate.executeWithoutResult(status -> interviewMapper.update(null,
                new LambdaUpdateWrapper<Interview>()
                        .eq(Interview::getId, interviewId)
                        .eq(Interview::getUserId, userId)
                        .eq(Interview::getStatus, "GENERATING")
                        .set(Interview::getStatus, "GENERATION_FAILED")));
    }

    private Interview getLockedInterview(Long interviewId, Long userId) {
        return interviewMapper.selectOne(new LambdaQueryWrapper<Interview>()
                .eq(Interview::getId, interviewId)
                .eq(Interview::getUserId, userId)
                .last("FOR UPDATE"));
    }

    private void requireCreated(Interview interview) {
        if (interview == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "面试不存在或不属于当前用户");
        }
        if (!"CREATED".equals(interview.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "面试已开始或已完成，请刷新页面");
        }
    }

    private void requireQuestionCount(Interview interview, int maximum) {
        if (interview.getTotalQuestions() == null || interview.getTotalQuestions() < 1
                || interview.getTotalQuestions() > maximum) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "面试题目数量无效，请重新创建面试");
        }
    }

    public Interview practice(Long userId) {
        List<Question> available = questionMapper.selectList(new LambdaQueryWrapper<Question>()
                .eq(Question::getStatus, 1).orderByAsc(Question::getId));
        Question first = available.stream().filter(q -> q.getJobType() != null && !q.getJobType().isBlank()
                        && List.of("EASY", "MEDIUM", "HARD").contains(q.getDifficulty()))
                .findFirst().orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT,
                        "题库暂无可用题目，请先添加题目后再开始模拟面试"));
        int count = (int) available.stream().filter(q -> first.getJobType().equals(q.getJobType())
                && first.getDifficulty().equals(q.getDifficulty())).count();
        InterviewCreateRequest request = new InterviewCreateRequest();
        request.setJobType(first.getJobType());
        request.setDifficulty(first.getDifficulty());
        request.setMode("QUESTION_BANK");
        request.setTotalQuestions(Math.min(5, count));
        Interview interview = create(userId, request);
        return start(interview.getId(), userId);
    }

    @Transactional
    public Interview finish(Long interviewId, Long userId) {
        Interview interview = getOwnedInterview(interviewId, userId);
        if (interview == null || !"IN_PROGRESS".equals(interview.getStatus())) return null;
        if (!interview.getAnsweredQuestions().equals(interview.getTotalQuestions())) return null;
        interview.setStatus("FINISHED");
        interview.setFinishedAt(LocalDateTime.now());
        interviewMapper.updateById(interview);
        return interview;
    }
}
