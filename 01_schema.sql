-- ============================================================
-- InterviewAI — AI 模拟面试与能力评估平台
-- 全新数据库建表脚本（MySQL 8.0.16+，CHECK 约束需此版本）
-- 字符集：utf8mb4（支持表情与生僻字）
-- 引擎：InnoDB（支持事务与外键）
-- 执行方式：mysql -uroot -p < 01_schema.sql
-- ============================================================

-- 安全边界：不删除已有数据库；已有业务表时 CREATE TABLE 报错，不能作为升级脚本。
-- 已有库的增量升级由项目中 SchemaMigration / EmailEncryptionMigration 负责。
SET NAMES utf8mb4;
CREATE DATABASE IF NOT EXISTS interview_ai DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE interview_ai;

-- ------------------------------------------------------------
-- 1. sys_user 用户表
-- 存储注册登录信息。role 区分普通用户与管理员，status 控制账号可用性。
-- 密码使用 BCrypt 不可逆哈希；邮箱使用 AES-256-GCM，摘要使用 HMAC-SHA256。
-- ------------------------------------------------------------
CREATE TABLE sys_user (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '用户ID，主键',
    username    VARCHAR(50)  NOT NULL                COMMENT '登录用户名，唯一',
    password    VARCHAR(100) NOT NULL                COMMENT '登录密码（BCrypt 哈希）',
    real_name   VARCHAR(50)  NULL                    COMMENT '真实姓名',
    email       VARCHAR(512) NULL                    COMMENT '邮箱 AES-256-GCM 密文',
    email_hash  VARCHAR(64) CHARACTER SET ascii COLLATE ascii_bin NULL COMMENT '规范化邮箱 HMAC-SHA256 摘要',
    phone       VARCHAR(20)  NULL                    COMMENT '手机号',
    role        VARCHAR(20)  NOT NULL DEFAULT 'USER' COMMENT '角色：USER-普通用户 / ADMIN-管理员',
    avatar      VARCHAR(255) NULL                    COMMENT '头像URL',
    status      TINYINT      NOT NULL DEFAULT 1      COMMENT '状态：1-正常 / 0-禁用',
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_sys_user_username (username),
    UNIQUE KEY uk_sys_user_email_hash (email_hash)
) ENGINE=InnoDB COMMENT='用户表';

-- ------------------------------------------------------------
-- 2. resume 简历表
-- 一个用户可维护多份简历，参加面试时可选择其中一份。
-- ------------------------------------------------------------
CREATE TABLE resume (
    id                 BIGINT       NOT NULL AUTO_INCREMENT COMMENT '简历ID，主键',
    user_id            BIGINT       NOT NULL                COMMENT '所属用户ID',
    title              VARCHAR(100) NOT NULL                COMMENT '简历标题',
    education          VARCHAR(50)  NULL                    COMMENT '最高学历',
    major              VARCHAR(50)  NULL                    COMMENT '专业',
    school             VARCHAR(100) NULL                    COMMENT '学校',
    graduation_year    INT          NULL                    COMMENT '毕业年份',
    skills             TEXT         NULL                    COMMENT '技能清单',
    work_experience    TEXT         NULL                    COMMENT '工作/实习经历',
    project_experience TEXT         NULL                    COMMENT '项目经历',
    resume_text        LONGTEXT     NULL                    COMMENT '简历全文（可由上传解析）',
    created_at         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_resume_user (user_id),
    CONSTRAINT fk_resume_user FOREIGN KEY (user_id) REFERENCES sys_user (id) ON DELETE CASCADE
) ENGINE=InnoDB COMMENT='简历表';

-- ------------------------------------------------------------
-- 3. question 题库表
-- 管理员维护的面试题库，支持按岗位/难度/分类筛选。
-- 当前 AI 动态题目直接写入 interview_question 快照，不自动写入题库。
-- ------------------------------------------------------------
CREATE TABLE question (
    id              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '题目ID，主键',
    title           VARCHAR(200) NOT NULL                COMMENT '题目标题',
    content         TEXT         NOT NULL                COMMENT '题目内容（完整题干）',
    category        VARCHAR(50)  NULL                    COMMENT '分类：专业知识/项目经验/场景设计/编程基础',
    job_type        VARCHAR(50)  NOT NULL                COMMENT '适用岗位：Java后端/前端/Python/通用',
    difficulty      VARCHAR(20)  NOT NULL DEFAULT 'MEDIUM' COMMENT '难度：EASY/MEDIUM/HARD',
    reference_answer TEXT        NULL                    COMMENT '参考答案',
    keywords        VARCHAR(255) NULL                    COMMENT '评分关键词（逗号分隔，供AI评分参考）',
    source          VARCHAR(20)  NOT NULL DEFAULT 'ADMIN' COMMENT '来源：ADMIN-管理员录入 / AI-生成',
    status          TINYINT      NOT NULL DEFAULT 1      COMMENT '状态：1-启用 / 0-停用',
    created_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_question_filter (job_type, difficulty, status)
) ENGINE=InnoDB COMMENT='面试题库表';

-- ------------------------------------------------------------
-- 4. interview 面试记录表
-- 用户发起的一次完整模拟面试，是整个业务流的主线。
-- ------------------------------------------------------------
CREATE TABLE interview (
    id                 BIGINT        NOT NULL AUTO_INCREMENT COMMENT '面试ID，主键',
    user_id            BIGINT        NOT NULL                COMMENT '面试者用户ID',
    resume_id          BIGINT        NULL                    COMMENT '使用的简历ID（可为空）',
    job_type           VARCHAR(50)   NOT NULL                COMMENT '面试岗位方向',
    difficulty         VARCHAR(20)   NOT NULL DEFAULT 'MEDIUM' COMMENT '难度：EASY/MEDIUM/HARD',
    mode               VARCHAR(20)   NOT NULL DEFAULT 'QUESTION_BANK' COMMENT '模式：QUESTION_BANK-题库 / AI-动态出题',
    total_questions    INT           NOT NULL DEFAULT 0      COMMENT '计划题目总数',
    answered_questions INT           NOT NULL DEFAULT 0      COMMENT '已回答题目数',
    total_score        DECIMAL(5,1)  NULL                    COMMENT '整场面试总得分（完成后写入）',
    status             VARCHAR(30)   NOT NULL DEFAULT 'CREATED' COMMENT '状态：CREATED/GENERATING/GENERATION_FAILED/IN_PROGRESS/FINISHED',
    started_at         DATETIME      NULL                    COMMENT '开始时间',
    finished_at        DATETIME      NULL                    COMMENT '结束时间',
    created_at         DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    KEY idx_interview_user_status (user_id, status),
    KEY idx_interview_user_created (user_id, created_at),
    CONSTRAINT chk_interview_score CHECK (total_score BETWEEN 0 AND 100),
    CONSTRAINT chk_interview_counts CHECK (total_questions >= 0 AND answered_questions BETWEEN 0 AND total_questions),
    CONSTRAINT chk_interview_mode CHECK (mode IN ('QUESTION_BANK', 'AI')),
    CONSTRAINT fk_interview_user   FOREIGN KEY (user_id)   REFERENCES sys_user (id) ON DELETE CASCADE,
    CONSTRAINT fk_interview_resume FOREIGN KEY (resume_id) REFERENCES resume (id)   ON DELETE SET NULL
) ENGINE=InnoDB COMMENT='面试记录表';

-- ------------------------------------------------------------
-- 5. interview_question 面试题目记录表（中间表）
-- 题库与面试是多对多关系，此表负责关联两者。
-- 关键设计：开始面试时保存题干、参考答案和关键词快照；AI 题目的 question_id 为空。
-- 之后题库修改或删除均不影响历史面试记录。
-- ------------------------------------------------------------
CREATE TABLE interview_question (
    id               BIGINT       NOT NULL AUTO_INCREMENT COMMENT '面试题目ID，主键',
    interview_id     BIGINT       NOT NULL                COMMENT '所属面试ID',
    question_id      BIGINT       NULL                    COMMENT '来源题目ID（AI临时题可为空）',
    question_order   INT          NOT NULL DEFAULT 1      COMMENT '题目顺序（第几题）',
    question_content TEXT         NOT NULL                COMMENT '题目内容快照（开始时保存）',
    question_type    VARCHAR(20)  NOT NULL DEFAULT 'QUESTION_BANK' COMMENT '题目来源：QUESTION_BANK / AI',
    reference_answer TEXT         NULL                    COMMENT '参考答案快照，不向答题端公开',
    keywords         VARCHAR(500) NULL                    COMMENT '评分关键词快照',
    ai_model         VARCHAR(100) NULL                    COMMENT 'AI 出题所用模型',
    score            DECIMAL(5,1) NULL                    COMMENT '该题得分（评分后写入）',
    status           VARCHAR(20)  NOT NULL DEFAULT 'PENDING' COMMENT '状态：PENDING-待回答 / ANSWERED-已回答 / EVALUATED-已评分',
    created_at       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    -- 唯一索引同时支持按面试查询并按题号排序，避免重复题号。
    UNIQUE KEY uk_interview_question_order (interview_id, question_order),
    CONSTRAINT chk_iq_order CHECK (question_order >= 1),
    CONSTRAINT chk_iq_score CHECK (score BETWEEN 0 AND 100),
    CONSTRAINT fk_iq_interview FOREIGN KEY (interview_id) REFERENCES interview (id) ON DELETE CASCADE,
    CONSTRAINT fk_iq_question  FOREIGN KEY (question_id)  REFERENCES question (id)  ON DELETE SET NULL
) ENGINE=InnoDB COMMENT='面试题目记录表（题库-面试多对多中间表，含题目快照）';

-- ------------------------------------------------------------
-- 6. answer 回答表
-- 用户对每道面试题的回答及 AI 分析结果。
-- 与 interview_question 一对一：每道面试题只有一份正式回答。
-- user_id、interview_id 与题目的归属一致性仍由后端业务层校验。
-- ------------------------------------------------------------
CREATE TABLE answer (
    id                    BIGINT   NOT NULL AUTO_INCREMENT COMMENT '回答ID，主键',
    interview_id          BIGINT   NOT NULL                COMMENT '所属面试ID',
    interview_question_id BIGINT   NOT NULL                COMMENT '对应的面试题目ID（一对一）',
    user_id               BIGINT   NOT NULL                COMMENT '回答者用户ID',
    answer_content        LONGTEXT NULL                    COMMENT '回答内容',
    answer_time           INT      NULL                    COMMENT '答题用时（秒）',
    ai_score              DECIMAL(5,1) NULL                COMMENT 'AI 评分（百分制）',
    ai_feedback           TEXT     NULL                    COMMENT 'AI 综合点评',
    ai_advantages         TEXT     NULL                    COMMENT 'AI 指出的优点（JSON数组）',
    ai_weaknesses         TEXT     NULL                    COMMENT 'AI 指出的不足（JSON数组）',
    ai_suggestion         TEXT     NULL                    COMMENT 'AI 改进建议',
    status                VARCHAR(20) NOT NULL DEFAULT 'SUBMITTED' COMMENT '状态：DRAFT-草稿 / SUBMITTED-已提交 / EVALUATED-已评分',
    created_at            DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at            DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_answer_question (interview_question_id),
    KEY idx_answer_interview (interview_id),
    KEY idx_answer_user (user_id),
    CONSTRAINT chk_answer_score CHECK (ai_score BETWEEN 0 AND 100),
    CONSTRAINT chk_answer_time CHECK (answer_time >= 0),
    CONSTRAINT fk_answer_interview FOREIGN KEY (interview_id)          REFERENCES interview (id)          ON DELETE CASCADE,
    CONSTRAINT fk_answer_question  FOREIGN KEY (interview_question_id) REFERENCES interview_question (id) ON DELETE CASCADE,
    CONSTRAINT fk_answer_user      FOREIGN KEY (user_id)               REFERENCES sys_user (id)           ON DELETE CASCADE
) ENGINE=InnoDB COMMENT='回答表（含 AI 分析结果）';

-- ------------------------------------------------------------
-- 7. evaluation 能力评估表
-- 一次面试完成后的综合评估报告，与面试一对一。
-- 五个分项维度用于雷达图，overall_score 为独立的综合得分。
-- JSON 数组保持 TEXT，与当前 Java String 映射兼容，避免未经验证更换字段类型。
-- ------------------------------------------------------------
CREATE TABLE evaluation (
    id                 BIGINT        NOT NULL AUTO_INCREMENT COMMENT '评估ID，主键',
    interview_id       BIGINT        NOT NULL                COMMENT '所属面试ID（一对一）',
    user_id            BIGINT        NOT NULL                COMMENT '被评估用户ID',
    overall_score      DECIMAL(5,1)  NOT NULL DEFAULT 0      COMMENT '综合得分（百分制）',
    professional_score DECIMAL(5,1)  NULL                    COMMENT '专业能力分',
    communication_score DECIMAL(5,1) NULL                    COMMENT '沟通能力分',
    logic_score        DECIMAL(5,1)  NULL                    COMMENT '逻辑能力分',
    expression_score   DECIMAL(5,1)  NULL                    COMMENT '表达能力分',
    knowledge_score    DECIMAL(5,1)  NULL                    COMMENT '知识掌握度分',
    summary            TEXT          NULL                    COMMENT '总体评价',
    strengths          TEXT          NULL                    COMMENT '优势总结（JSON数组）',
    weaknesses         TEXT          NULL                    COMMENT '不足总结（JSON数组）',
    suggestions        TEXT          NULL                    COMMENT '学习提升建议（JSON数组）',
    ai_model           VARCHAR(100)  NULL                    COMMENT '生成报告实际使用的AI模型',
    created_at         DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_evaluation_interview (interview_id),
    KEY idx_evaluation_user (user_id),
    CONSTRAINT chk_evaluation_scores CHECK (
        overall_score BETWEEN 0 AND 100
        AND (professional_score IS NULL OR professional_score BETWEEN 0 AND 100)
        AND (communication_score IS NULL OR communication_score BETWEEN 0 AND 100)
        AND (logic_score IS NULL OR logic_score BETWEEN 0 AND 100)
        AND (expression_score IS NULL OR expression_score BETWEEN 0 AND 100)
        AND (knowledge_score IS NULL OR knowledge_score BETWEEN 0 AND 100)
    ),
    CONSTRAINT fk_evaluation_interview FOREIGN KEY (interview_id) REFERENCES interview (id) ON DELETE CASCADE,
    CONSTRAINT fk_evaluation_user      FOREIGN KEY (user_id)      REFERENCES sys_user (id)    ON DELETE CASCADE
) ENGINE=InnoDB COMMENT='能力评估表（雷达图数据来源）';

-- ------------------------------------------------------------
-- 8. ai_call_log AI 调用日志表
-- 记录每一次 DeepSeek API 调用：类型、耗时、token 消耗与成败。
-- 既是管理员统计功能，也是排查 AI 故障的主要依据。
-- ------------------------------------------------------------
CREATE TABLE ai_call_log (
    id             BIGINT       NOT NULL AUTO_INCREMENT COMMENT '日志ID，主键',
    user_id        BIGINT       NULL                    COMMENT '触发调用的用户ID',
    interview_id   BIGINT       NULL                    COMMENT '关联的面试ID',
    -- 字段名必须与 AiCallLog 实体及统计 SQL 一致；不记录提示词、简历、答案或 API Key。
    operation      VARCHAR(40)  NOT NULL                COMMENT '调用用途',
    model          VARCHAR(100) NULL                    COMMENT '实际调用的模型',
    prompt_tokens  INT          NULL                    COMMENT '输入 token；未知时为 NULL',
    completion_tokens INT       NULL                    COMMENT '输出 token；未知时为 NULL',
    total_tokens   INT          NULL                    COMMENT 'API 返回的总 token 数',
    status         VARCHAR(20)  NOT NULL DEFAULT 'SUCCESS' COMMENT '调用结果：SUCCESS-成功 / FAILED-失败',
    error_message  VARCHAR(1000) NULL                   COMMENT '失败时的错误摘要',
    duration_ms    BIGINT       NULL                    COMMENT '调用耗时（毫秒）',
    created_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    KEY idx_ai_call_log_created_at (created_at),
    KEY idx_ai_call_log_user_id (user_id),
    KEY idx_ai_call_log_operation_status (operation, status),
    CONSTRAINT chk_ai_call_log_usage CHECK (
        (prompt_tokens IS NULL OR prompt_tokens >= 0)
        AND (completion_tokens IS NULL OR completion_tokens >= 0)
        AND (total_tokens IS NULL OR total_tokens >= 0)
        AND (duration_ms IS NULL OR duration_ms >= 0)
    ),
    CONSTRAINT fk_call_log_user      FOREIGN KEY (user_id)      REFERENCES sys_user (id)    ON DELETE SET NULL,
    CONSTRAINT fk_call_log_interview FOREIGN KEY (interview_id) REFERENCES interview (id)   ON DELETE SET NULL
) ENGINE=InnoDB COMMENT='AI 调用日志表';

-- ------------------------------------------------------------
-- 9. v_interview_overview 面试总览视图
-- 面向历史列表、管理员查询和报表，将用户、简历、答题进度、评估结果统一封装。
-- 不暴露密码、邮箱密文等敏感字段；视图只读，写操作仍通过业务表完成。
-- ------------------------------------------------------------
CREATE OR REPLACE VIEW v_interview_overview AS
SELECT i.id AS interview_id,
       i.user_id,
       u.username,
       i.resume_id,
       r.title AS resume_title,
       i.job_type,
       i.difficulty,
       i.mode,
       i.status,
       i.total_questions,
       i.answered_questions,
       COUNT(DISTINCT iq.id) AS actual_question_count,
       COUNT(DISTINCT CASE WHEN a.status IN ('SUBMITTED', 'EVALUATED') THEN a.id END) AS actual_answered_count,
       i.total_score,
       e.overall_score AS evaluation_score,
       i.started_at,
       i.finished_at,
       i.created_at
FROM interview i
JOIN sys_user u ON u.id = i.user_id
LEFT JOIN resume r ON r.id = i.resume_id
LEFT JOIN interview_question iq ON iq.interview_id = i.id
LEFT JOIN answer a ON a.interview_question_id = iq.id
LEFT JOIN evaluation e ON e.interview_id = i.id
GROUP BY i.id, i.user_id, u.username, i.resume_id, r.title, i.job_type,
         i.difficulty, i.mode, i.status, i.total_questions,
         i.answered_questions, i.total_score, e.overall_score,
         i.started_at, i.finished_at, i.created_at;

-- ------------------------------------------------------------
-- 10. 面试进度存储过程与回答触发器
-- 过程从事实表重新计算 answered_questions，避免并发提交时“+1”计数漂移。
-- total_score 仍由综合评估模块维护，不能用单题平均分覆盖综合评分。
-- 触发器覆盖直接新增、修改、删除回答；MySQL 外键级联操作本身不会触发触发器。
-- ------------------------------------------------------------
DELIMITER $$
CREATE PROCEDURE sp_recalculate_interview_progress(IN p_interview_id BIGINT)
SQL SECURITY INVOKER
BEGIN
    UPDATE interview i
    SET i.answered_questions = (
            SELECT COUNT(*)
            FROM answer a
            WHERE a.interview_id = p_interview_id
              AND a.status IN ('SUBMITTED', 'EVALUATED')
        )
    WHERE i.id = p_interview_id;
END$$

CREATE TRIGGER trg_answer_after_insert
AFTER INSERT ON answer
FOR EACH ROW
BEGIN
    CALL sp_recalculate_interview_progress(NEW.interview_id);
END$$

CREATE TRIGGER trg_answer_after_update
AFTER UPDATE ON answer
FOR EACH ROW
BEGIN
    CALL sp_recalculate_interview_progress( NEW.interview_id);
    IF OLD.interview_id <> NEW.interview_id THEN
        CALL sp_recalculate_interview_progress(OLD.interview_id);
    END IF;
END$$

CREATE TRIGGER trg_answer_after_delete
AFTER DELETE ON answer
FOR EACH ROW
BEGIN
    CALL sp_recalculate_interview_progress(OLD.interview_id);
END$$
DELIMITER ;

-- ------------------------------------------------------------
-- 11. v_ai_call_summary AI 调用汇总视图
-- 将管理员统计所需的聚合逻辑集中在数据库层，避免接口重复编写聚合 SQL。
-- 视图不保存数据，统计结果始终来自最新的 ai_call_log 明细。
-- ------------------------------------------------------------
CREATE OR REPLACE VIEW v_ai_call_summary AS
SELECT
    COUNT(*) AS totalCalls,
    COALESCE(SUM(CASE WHEN status = 'SUCCESS' THEN 1 ELSE 0 END), 0) AS successCalls,
    COALESCE(SUM(CASE WHEN status = 'FAILED' THEN 1 ELSE 0 END), 0) AS failedCalls,
    COALESCE(SUM(total_tokens), 0) AS totalTokens,
    COALESCE(ROUND(AVG(duration_ms)), 0) AS averageDurationMs
FROM ai_call_log;
