package com.jtlee.interview_ai.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.jtlee.interview_ai.dto.AnswerSubmitRequest;
import com.jtlee.interview_ai.entity.Answer;
import com.jtlee.interview_ai.entity.Interview;
import com.jtlee.interview_ai.entity.InterviewQuestion;
import com.jtlee.interview_ai.mapper.AnswerMapper;
import com.jtlee.interview_ai.mapper.InterviewMapper;
import com.jtlee.interview_ai.mapper.InterviewQuestionMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class AnswerService {

    private final AnswerMapper answerMapper;
    private final InterviewMapper interviewMapper;
    private final InterviewQuestionMapper interviewQuestionMapper;

    public AnswerService(
            AnswerMapper answerMapper,
            InterviewMapper interviewMapper,
            InterviewQuestionMapper interviewQuestionMapper
    ) {
        this.answerMapper = answerMapper;
        this.interviewMapper = interviewMapper;
        this.interviewQuestionMapper = interviewQuestionMapper;
    }

    public List<Answer> listByInterview(
            Long interviewId,
            Long userId
    ) {
        Interview interview = interviewMapper.selectOne(
                new LambdaQueryWrapper<Interview>()
                        .eq(Interview::getId, interviewId)
                        .eq(Interview::getUserId, userId)
        );

        if (interview == null) {
            return null;
        }

        return answerMapper.selectList(
                new LambdaQueryWrapper<Answer>()
                        .eq(Answer::getInterviewId, interviewId)
                        .eq(Answer::getUserId, userId)
                        .orderByAsc(Answer::getCreatedAt)
        );
    }

    @Transactional
    public Answer submit(
            Long interviewId,
            Long interviewQuestionId,
            Long userId,
            AnswerSubmitRequest request
    ) {
        Interview interview = interviewMapper.selectOne(
                new LambdaQueryWrapper<Interview>()
                        .eq(Interview::getId, interviewId)
                        .eq(Interview::getUserId, userId)
        );

        if (interview == null
                || !"IN_PROGRESS".equals(interview.getStatus())) {
            return null;
        }

        InterviewQuestion interviewQuestion =
                interviewQuestionMapper.selectOne(
                        new LambdaQueryWrapper<InterviewQuestion>()
                                .eq(InterviewQuestion::getId,
                                        interviewQuestionId)
                                .eq(InterviewQuestion::getInterviewId,
                                        interviewId)
                                .eq(InterviewQuestion::getStatus,
                                        "PENDING")
                );

        if (interviewQuestion == null) {
            return null;
        }

        Answer oldAnswer = answerMapper.selectOne(
                new LambdaQueryWrapper<Answer>()
                        .eq(Answer::getInterviewQuestionId,
                                interviewQuestionId)
        );

        if (oldAnswer != null) {
            return null;
        }

        LocalDateTime now = LocalDateTime.now();

        Answer answer = new Answer();
        answer.setInterviewId(interviewId);
        answer.setInterviewQuestionId(interviewQuestionId);
        answer.setUserId(userId);
        answer.setAnswerContent(request.getAnswerContent());
        answer.setAnswerTime(request.getAnswerTime());
        answer.setStatus("SUBMITTED");
        answer.setCreatedAt(now);
        answer.setUpdatedAt(now);

        answerMapper.insert(answer);

        interviewQuestion.setStatus("ANSWERED");
        interviewQuestionMapper.updateById(interviewQuestion);

        // answered_questions 是派生数据，由数据库触发器通过重新计数维护，
        // 避免并发提交时在应用层执行“读取后加一”造成更新丢失。

        return answer;
    }
}
