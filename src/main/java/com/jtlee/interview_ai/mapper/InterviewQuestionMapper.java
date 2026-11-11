package com.jtlee.interview_ai.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.jtlee.interview_ai.entity.InterviewQuestion;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface InterviewQuestionMapper
        extends BaseMapper<InterviewQuestion> {
}