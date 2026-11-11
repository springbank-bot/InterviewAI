package com.jtlee.interview_ai.service;

import com.jtlee.interview_ai.dto.AiGeneratedQuestion;
import com.jtlee.interview_ai.entity.Interview;
import com.jtlee.interview_ai.entity.InterviewQuestion;
import com.jtlee.interview_ai.mapper.InterviewMapper;
import com.jtlee.interview_ai.mapper.InterviewQuestionMapper;
import com.jtlee.interview_ai.mapper.QuestionMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class InterviewServiceTests {

    @Mock private InterviewMapper interviewMapper;
    @Mock private ResumeService resumeService;
    @Mock private QuestionMapper questionMapper;
    @Mock private InterviewQuestionMapper interviewQuestionMapper;
    @Mock private AiQuestionGenerationService aiQuestionGenerationService;
    @Mock private PlatformTransactionManager transactionManager;
    @Mock private TransactionStatus transactionStatus;

    @Test
    void startAiInterviewSavesIndependentQuestionSnapshot() {
        Interview interview = new Interview();
        interview.setId(6L);
        interview.setUserId(9L);
        interview.setMode("AI");
        interview.setJobType("Java 后端");
        interview.setDifficulty("MEDIUM");
        interview.setTotalQuestions(1);
        interview.setAnsweredQuestions(0);
        interview.setStatus("CREATED");

        when(transactionManager.getTransaction(any())).thenReturn(transactionStatus);
        when(interviewMapper.selectOne(any())).thenReturn(interview);
        when(aiQuestionGenerationService.generate(interview, null)).thenReturn(List.of(
                new AiGeneratedQuestion("请解释 JVM 内存模型。", "Java",
                        "包含堆、栈和方法区。", "JVM,堆,栈")
        ));
        when(aiQuestionGenerationService.getModel()).thenReturn("deepseek-test");

        Interview result = service().start(6L, 9L);

        assertEquals("IN_PROGRESS", result.getStatus());
        ArgumentCaptor<InterviewQuestion> question =
                ArgumentCaptor.forClass(InterviewQuestion.class);
        verify(interviewQuestionMapper).insert(question.capture());
        assertNull(question.getValue().getQuestionId());
        assertEquals("AI", question.getValue().getQuestionType());
        assertEquals("deepseek-test", question.getValue().getAiModel());
        assertEquals("请解释 JVM 内存模型。", question.getValue().getQuestionContent());
        verify(interviewMapper, atLeast(2)).updateById(interview);
    }

    private InterviewService service() {
        return new InterviewService(
                interviewMapper,
                resumeService,
                questionMapper,
                interviewQuestionMapper,
                aiQuestionGenerationService,
                transactionManager
        );
    }

    @Test
    void duplicateStartWhileGeneratingDoesNotCallAi() {
        Interview interview = new Interview();
        interview.setId(6L);
        interview.setUserId(9L);
        interview.setMode("AI");
        interview.setStatus("GENERATING");
        when(interviewMapper.selectOne(any())).thenReturn(interview);
        when(transactionManager.getTransaction(any())).thenReturn(transactionStatus);

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service().start(6L, 9L));
        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        verifyNoInteractions(aiQuestionGenerationService, interviewQuestionMapper);
    }

    @Test
    void generationFailureMarksFailedWithoutSavingQuestions() {
        Interview interview = new Interview();
        interview.setId(6L);
        interview.setUserId(9L);
        interview.setMode("AI");
        interview.setTotalQuestions(1);
        interview.setStatus("CREATED");
        when(interviewMapper.selectOne(any())).thenReturn(interview);
        when(transactionManager.getTransaction(any())).thenReturn(transactionStatus);
        when(aiQuestionGenerationService.generate(interview, null))
                .thenThrow(new ResponseStatusException(HttpStatus.BAD_GATEWAY, "AI 调用失败"));

        assertThrows(ResponseStatusException.class, () -> service().start(6L, 9L));
        verify(interviewMapper).update(org.mockito.ArgumentMatchers.isNull(),
                any(com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper.class));
        verifyNoInteractions(interviewQuestionMapper);
    }
}
