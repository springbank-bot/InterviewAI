package com.jtlee.interview_ai.service;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.jtlee.interview_ai.entity.Question;
import com.jtlee.interview_ai.mapper.QuestionMapper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class QuestionServiceTests {

    @BeforeAll
    static void initializeQuestionMetadata() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(
                new MybatisConfiguration(), "question-test");
        TableInfoHelper.initTableInfo(assistant, Question.class);
    }

    @Mock
    private QuestionMapper questionMapper;

    @Test
    void searchesEnabledQuestionsByKeywordJobAndDifficulty() {
        List<Question> expected = List.of(new Question());
        when(questionMapper.selectList(any())).thenReturn(expected);

        List<Question> result = service().listEnabledQuestions(
                "  JVM  ", " Java ", " MEDIUM ");

        assertSame(expected, result);

        ArgumentCaptor<Wrapper> captor = ArgumentCaptor.forClass(Wrapper.class);
        verify(questionMapper).selectList(captor.capture());
        LambdaQueryWrapper<Question> wrapper =
                (LambdaQueryWrapper<Question>) captor.getValue();
        String sql = wrapper.getSqlSegment();
        String normalizedSql = sql.toLowerCase();

        assertTrue(normalizedSql.contains("status"));
        assertTrue(normalizedSql.contains("title like"));
        assertTrue(normalizedSql.contains("content like"));
        assertTrue(normalizedSql.contains("keywords like"));
        assertTrue(normalizedSql.contains("job_type"));
        assertTrue(normalizedSql.contains("difficulty"));
        assertTrue(normalizedSql.contains("created_at"));
        assertEquals(2, countOccurrences(normalizedSql, " or "));
        assertTrue(wrapper.getParamNameValuePairs().containsValue(1));
        assertTrue(wrapper.getParamNameValuePairs().containsValue("%JVM%"));
        assertTrue(wrapper.getParamNameValuePairs().containsValue("Java"));
        assertTrue(wrapper.getParamNameValuePairs().containsValue("MEDIUM"));
    }

    @Test
    void omitsOptionalFiltersWhenTheyAreBlank() {
        when(questionMapper.selectList(any())).thenReturn(List.of());

        service().listEnabledQuestions("  ", null, "");

        ArgumentCaptor<Wrapper> captor = ArgumentCaptor.forClass(Wrapper.class);
        verify(questionMapper).selectList(captor.capture());
        LambdaQueryWrapper<Question> wrapper =
                (LambdaQueryWrapper<Question>) captor.getValue();
        String sql = wrapper.getSqlSegment().toLowerCase();

        assertTrue(sql.contains("status"));
        assertTrue(sql.contains("created_at"));
        assertTrue(!sql.contains(" like "));
        assertTrue(!sql.contains("job_type"));
        assertTrue(!sql.contains("difficulty"));
        assertEquals(1, wrapper.getParamNameValuePairs().size());
        assertTrue(wrapper.getParamNameValuePairs().containsValue(1));
    }

    private QuestionService service() {
        return new QuestionService(questionMapper);
    }

    private int countOccurrences(String text, String needle) {
        int count = 0;
        int index = 0;
        while ((index = text.indexOf(needle, index)) >= 0) {
            count++;
            index += needle.length();
        }
        return count;
    }
}
