package com.jtlee.interview_ai.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.jtlee.interview_ai.dto.EvaluationGenerationResult;
import com.jtlee.interview_ai.entity.Evaluation;
import com.jtlee.interview_ai.entity.Interview;
import com.jtlee.interview_ai.mapper.AnswerMapper;
import com.jtlee.interview_ai.mapper.EvaluationMapper;
import com.jtlee.interview_ai.mapper.InterviewMapper;
import com.jtlee.interview_ai.mapper.InterviewQuestionMapper;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.PlatformTransactionManager;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EvaluationServiceTests {

    @Mock
    private InterviewMapper interviewMapper;

    @Mock
    private InterviewQuestionMapper interviewQuestionMapper;

    @Mock
    private AnswerMapper answerMapper;

    @Mock
    private EvaluationMapper evaluationMapper;

    @Mock
    private DeepSeekService deepSeekService;

    @Mock
    private JsonMapper jsonMapper;

    @Mock
    private Validator validator;

    @Mock
    private PlatformTransactionManager transactionManager;

    @Test
    void generateReturnsExistingEvaluationWithoutCallingDeepSeek() {
        Interview interview = new Interview();
        interview.setId(6L);
        interview.setUserId(9L);
        interview.setStatus("FINISHED");

        Evaluation existing = new Evaluation();
        existing.setId(3L);
        existing.setInterviewId(6L);
        existing.setUserId(9L);

        when(interviewMapper.selectOne(
                any(LambdaQueryWrapper.class)
        )).thenReturn(interview);

        when(evaluationMapper.selectOne(
                any(LambdaQueryWrapper.class)
        )).thenReturn(existing);

        EvaluationService service = new EvaluationService(
                interviewMapper,
                interviewQuestionMapper,
                answerMapper,
                evaluationMapper,
                deepSeekService,
                jsonMapper,
                validator,
                transactionManager,
                "deepseek-flash"
        );

        EvaluationGenerationResult result =
                service.generate(6L, 9L);

        assertSame(existing, result.evaluation());
        assertFalse(result.created());

        verifyNoInteractions(deepSeekService);
    }
}