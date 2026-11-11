package com.jtlee.interview_ai.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.jtlee.interview_ai.entity.AiCallLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import java.util.Map;

@Mapper
public interface AiCallLogMapper extends BaseMapper<AiCallLog> {
    @Select("""
            /* 统计逻辑统一维护在 v_ai_call_summary 视图中。 */
            SELECT totalCalls, successCalls, failedCalls, totalTokens, averageDurationMs
            FROM v_ai_call_summary
            """)
    Map<String, Object> selectSummary();
}
