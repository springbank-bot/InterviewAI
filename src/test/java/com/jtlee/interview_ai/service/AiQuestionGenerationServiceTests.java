package com.jtlee.interview_ai.service;

import com.jtlee.interview_ai.dto.AiGeneratedQuestion;
import com.jtlee.interview_ai.entity.Interview;
import com.jtlee.interview_ai.entity.Resume;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AiQuestionGenerationServiceTests {

    @Mock
    private DeepSeekService deepSeekService;

    private AiQuestionGenerationService service;

    @BeforeEach
    void setUp() {
        Validator validator = Validation.buildDefaultValidatorFactory()
                .getValidator();
        service = new AiQuestionGenerationService(
                deepSeekService,
                JsonMapper.builder().build(),
                validator,
                "deepseek-test"
        );
    }

    @Test
    void generateReturnsValidatedQuestionsAndIncludesResumeInPrompt() {
        when(deepSeekService.generateJson(anyString(), any())).thenReturn("""
                {"questions":[
                  {"content":"请解释 JVM 内存模型。","category":"Java",
                   "referenceAnswer":"包含堆、虚拟机栈和方法区。","keywords":"JVM,堆,栈"},
                  {"content":"如何设计一个高并发接口？","category":"系统设计",
                   "referenceAnswer":"限流、缓存、异步化和水平扩展。","keywords":"并发,限流,缓存"}
                ]}
                """);

        Interview interview = interview(2);
        Resume resume = new Resume();
        resume.setSchool("测试大学");
        resume.setSkills("Java, Spring Boot");

        List<AiGeneratedQuestion> questions = service.generate(interview, resume);

        assertEquals(2, questions.size());
        assertEquals("请解释 JVM 内存模型。", questions.get(0).content());
        ArgumentCaptor<String> prompt = ArgumentCaptor.forClass(String.class);
        verify(deepSeekService).generateJson(prompt.capture(), any());
        assertTrue(prompt.getValue().contains("测试大学"));
        assertTrue(prompt.getValue().contains("Java 后端"));
    }

    @Test
    void generateRejectsWrongQuestionCount() {
        when(deepSeekService.generateJson(anyString(), any())).thenReturn("""
                {"questions":[{"content":"问题一","category":"Java",
                "referenceAnswer":"参考答案","keywords":"Java"}]}
                """);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.generate(interview(2), null)
        );

        assertEquals("AI 返回的题目数量不完整，请重试", exception.getReason());
    }

    @Test
    void generateRejectsDuplicateQuestions() {
        when(deepSeekService.generateJson(anyString(), any())).thenReturn("""
                {"questions":[
                  {"content":"解释 Spring IOC","category":"Spring",
                   "referenceAnswer":"依赖注入","keywords":"IOC"},
                  {"content":" 解释  Spring IOC ","category":"Spring",
                   "referenceAnswer":"控制反转","keywords":"IOC"}
                ]}
                """);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.generate(interview(2), null)
        );

        assertEquals("AI 返回了重复题目，请重试", exception.getReason());
    }

    private Interview interview(int count) {
        Interview interview = new Interview();
        interview.setJobType("Java 后端");
        interview.setDifficulty("MEDIUM");
        interview.setTotalQuestions(count);
        return interview;
    }

    @Test
    void generateRejectsNullQuestionRatherThanSavingInvalidSnapshot() {
        when(deepSeekService.generateJson(anyString(), any())).thenReturn("{\"questions\":[null]}");
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.generate(interview(1), null));
        assertEquals("AI 返回的题目内容不符合要求，请重试", error.getReason());
    }

    @Test
    void generateRejectsMalformedJson() {
        when(deepSeekService.generateJson(anyString(), any())).thenReturn("not JSON");
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.generate(interview(1), null));
        assertEquals("AI 返回的题目格式无法解析，请重试", error.getReason());
    }
}
