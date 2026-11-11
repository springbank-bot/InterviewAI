package com.jtlee.interview_ai.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.jtlee.interview_ai.entity.Resume;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ResumeMapper extends BaseMapper<Resume> {
}