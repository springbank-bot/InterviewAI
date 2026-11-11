-- ============================================================
-- InterviewAI — 种子数据脚本
-- 包含：管理员、测试用户、示例简历、10 道题库题、
--       一条完整的示例面试链（面试→题目→回答→评估→AI日志）
-- 密码均为 BCrypt 密文：
--       admin    / admin123
--       student  / 123456
-- 仅用于全新、空的数据库；重复执行会因主键/唯一约束报错，不覆盖已有数据。
-- 示例账号仅供本地演示；应用启动前须配置 EMAIL_ENCRYPTION_KEY。
-- 执行方式：mysql -uroot -p < 02_seed.sql
-- ============================================================
USE interview_ai;

-- 保持外键检查，不执行清库操作。导入时遇错应停止并回滚，不要使用 mysql --force。
SET NAMES utf8mb4;
START TRANSACTION;

-- ------------------------------------------------------------
-- 1. 用户（密码已 BCrypt 加密）
-- ------------------------------------------------------------
-- email_hash 留空：应用首次启动时会用 EMAIL_ENCRYPTION_KEY 加密邮箱并生成 HMAC-SHA256 摘要。
INSERT INTO sys_user (id, username, password, real_name, email, email_hash, phone, role, status) VALUES
(1, 'admin',   '$2a$10$jhnhIsYc1EBN0PlE2QmiFez0V75j4SysqbQ1kBwgjLT6RD6BGMbay', '系统管理员', 'admin@interviewai.local', NULL, NULL,          'ADMIN', 1),
(2, 'student', '$2a$10$6y0cqLSgzjhLT/zhTlCA1uE38hvkSM1DpN8rEmvA6MtUpvVwXOjHu', '李佳桐',     '150066915@qq.com',         NULL, '13800000000', 'USER',  1);

-- ------------------------------------------------------------
-- 2. 示例简历
-- ------------------------------------------------------------
INSERT INTO resume (id, user_id, title, education, major, school, graduation_year, skills, work_experience, project_experience, resume_text) VALUES
(1, 2, 'Java 后端开发求职简历', '本科在读', '计算机科学与技术', '示例大学', 2027,
 'Java, Spring Boot, MySQL, MyBatis-Plus, Redis, Vue 3, Git',
 '暂无实习经历，具备课程项目开发经验',
 '校园二手交易平台（Spring Boot + Vue）：负责商品模块与订单模块的接口设计与数据库建模；基于 DeepSeek 的模拟面试平台：负责题库管理与 AI 分析模块',
 '本科在读，主修计算机科学与技术。熟悉 Java 集合、JVM 基础与 Spring Boot 开发流程，能独立完成 MySQL 数据库建模与接口开发，了解 Redis 缓存与 JWT 认证机制。');

-- ------------------------------------------------------------
-- 3. 题库（10 道，覆盖岗位 × 难度 × 分类）
-- ------------------------------------------------------------
INSERT INTO question (id, title, content, category, job_type, difficulty, reference_answer, keywords, source, status) VALUES
(1, '请解释 Java 中 HashMap 的底层原理',
 '请从数据结构、put 流程、扩容机制、JDK 8 的树化优化等方面解释 HashMap 的底层实现原理。',
 '专业知识', 'Java后端', 'MEDIUM',
 'JDK 8 中 HashMap 底层为数组+链表+红黑树。put 时对 key 计算 hash（高16位异或低16位）确定桶下标；冲突时链表尾插，链表长度超过 8 且数组长度 ≥64 时树化为红黑树，退化阈值为 6。默认容量 16，负载因子 0.75，超过阈值扩容为 2 倍并 rehash。JDK 8 采用尾插法解决并发成环问题，但 HashMap 本身仍非线程安全，并发场景应使用 ConcurrentHashMap。',
 '数组,链表,红黑树,负载因子,扩容,哈希冲突,树化', 'ADMIN', 1),
(2, '描述 Spring Bean 的生命周期',
 '请描述 Spring 中一个 Bean 从实例化到销毁的完整生命周期，并说明常用扩展点。',
 '专业知识', 'Java后端', 'MEDIUM',
 '生命周期：实例化（构造器/工厂方法）→ 属性注入（依赖注入）→ Aware 接口回调（BeanNameAware、ApplicationContextAware）→ BeanPostProcessor 前置处理 → 初始化（@PostConstruct → InitializingBean.afterPropertiesSet → init-method）→ BeanPostProcessor 后置处理（AOP 代理多在此生成）→ 使用中 → 容器关闭时销毁（@PreDestroy → DisposableBean.destroy → destroy-method）。',
 '实例化,依赖注入,初始化,BeanPostProcessor,AOP,销毁回调', 'ADMIN', 1),
(3, '简述 == 与 equals() 的区别，以及为什么重写 equals 要重写 hashCode',
 '请说明 == 与 equals() 在基本类型与引用类型上的行为差异，并解释 hashCode 与 equals 的约定。',
 '编程基础', 'Java后端', 'EASY',
 '==：基本类型比较值，引用类型比较内存地址。equals()：Object 默认实现等同 ==，可被重写为按内容比较（如 String）。重写 equals 必须同时重写 hashCode：约定 equals 相等的两个对象 hashCode 必须相等，否则在 HashMap/HashSet 中会出现"相等对象分到不同桶"导致去重失效、查找错误。',
 '值比较,引用比较,内容比较,哈希约定,集合去重', 'ADMIN', 1),
(4, '设计一个短链接生成服务（如 t.cn/abc123）',
 '请给出整体架构、数据模型、生成算法、跳转流程，并讨论如何应对高并发读与防重复。',
 '场景设计', 'Java后端', 'HARD',
 '核心模型：短码→长URL 映射表（短码唯一索引、长URL 哈希索引、过期时间、访问计数）。生成：对长 URL + 随机盐做 MurmurHash/自增 ID，再 Base62 编码取 6~7 位；冲突时重盐重试或叠加自增序列。跳转：302（可统计访问）重定向，缓存热点短码（Redis）。防重复：长 URL 唯一索引，命中即复用旧码。高并发：读多写少，CDN+Redis 缓存，数据库层读写分离。安全：白名单校验长 URL 防恶意跳转。',
 '哈希,Base62,唯一索引,302重定向,缓存,冲突重试', 'ADMIN', 1),
(5, '列举 MySQL 索引失效的常见场景并给出规避方法',
 '请至少列举 5 种导致索引失效的写法或场景，并说明底层原因。',
 '专业知识', 'Java后端', 'MEDIUM',
 '常见失效场景：1) 对索引列使用函数或运算（如 WHERE YEAR(create_time)=2026），改写为范围查询可修复；2) 隐式类型转换（字符串列用数字比较）；3) 前导模糊匹配 LIKE ''%abc''，可改用覆盖索引或全文索引；4) OR 连接非索引列；5) 违反最左前缀（联合索引 a,b,c 单查 b,c）；6) 数据量过小优化器判定全表扫描更快。可用 EXPLAIN 查看 type 与 key 列验证。',
 '函数运算,隐式转换,前导模糊,最左前缀,EXPLAIN', 'ADMIN', 1),
(6, '解释 CSS 盒模型以及 box-sizing 的作用',
 '请说明标准盒模型与 IE 盒模型的差异，box-sizing 两个取值的效果，以及实际开发中的推荐用法。',
 '编程基础', '前端', 'EASY',
 '盒模型由 content、padding、border、margin 组成。标准盒模型（content-box）：width 仅指内容区，实际占宽 = width + padding + border。IE 盒模型（border-box）：width 已包含 padding 与 border，改动内边距不会撑大盒子。实际开发通常全局设置 * { box-sizing: border-box } 使布局宽度可控。',
 'content,padding,border,margin,content-box,border-box', 'ADMIN', 1),
(7, '说明 Vue 3 响应式系统的实现原理',
 '请解释 Proxy 相比 Object.defineProperty 的优势，以及 ref 与 reactive 的区别和依赖收集过程。',
 '专业知识', '前端', 'MEDIUM',
 'Vue 3 使用 Proxy 实现响应式：在 get 中进行依赖收集（track），在 set/deleteProperty 中触发更新（trigger）。相比 Vue 2 的 Object.defineProperty：Proxy 可拦截新增/删除属性、数组索引与 length 修改，无需递归初始化整个对象，性能更好。ref 用于基本类型与统一访问（通过 .value 的 getter/setter 包装），reactive 用于对象代理；解构 reactive 对象会丢失响应式，需要 toRefs。',
 'Proxy,依赖收集,track,trigger,ref,reactive,defineProperty', 'ADMIN', 1),
(8, '说明 Python 中列表与元组的区别及各自适用场景',
 '请从可变性、内存、性能、使用场景角度比较 list 与 tuple。',
 '编程基础', 'Python', 'EASY',
 'list 可变，tuple 不可变。tuple 创建后不能增删改，因此：可作为字典 key 与集合元素（list 不行）、创建与访问略快、内存更紧凑、可保护数据不被误改。list 适合元素会动态增删改的场景（收集数据、队列）。另：函数返回多值即 tuple；含可变元素的 tuple 内部元素仍可变。',
 '可变,不可变,字典key,性能,场景选择', 'ADMIN', 1),
(9, '介绍一个你最有挑战的项目，以及你解决过的最难的问题',
 '请按 STAR 结构（背景-任务-行动-结果）介绍项目，重点讲清楚问题的定位过程与解决方案。',
 '项目经验', '通用', 'MEDIUM',
 '参考答题框架：背景（项目目标与规模）→ 任务（自己负责的模块）→ 行动（遇到的具体问题：现象→排查手段如日志/断点/监控→定位根因→解决方案与取舍）→ 结果（量化指标：性能提升、缺陷减少、用户量）。重点考察：问题定位思路是否系统、是否有取舍意识、表达是否结构化。',
 'STAR,问题定位,排查过程,量化结果,结构化表达', 'ADMIN', 1),
(10, '你为什么选择当前的技术方向？未来三年的学习规划是什么？',
 '请结合自身经历说明选择动机，并给出可执行的学习路径。',
 '项目经验', '通用', 'EASY',
 '参考答题框架：动机（具体事件或兴趣起点，避免空谈热爱）→ 已付出的行动（自学课程、项目实践）→ 三年规划（短期：夯实基础与工程能力；中期：实习/项目深耕某领域；长期：成为能独立负责模块的工程师）。考察表达逻辑与自我认知的真实性。',
 '动机,行动证明,学习规划,自我认知', 'ADMIN', 1);

-- ------------------------------------------------------------
-- 4. 示例面试链：student 的一次已完成 Java 后端面试
-- ------------------------------------------------------------
INSERT INTO interview (id, user_id, resume_id, job_type, difficulty, mode, total_questions, answered_questions, total_score, status, started_at, finished_at, created_at) VALUES
(1, 2, 1, 'Java后端', 'MEDIUM', 'QUESTION_BANK', 3, 3, 82.0, 'FINISHED',
 '2026-10-05 10:00:00', '2026-10-05 10:35:00', '2026-10-05 09:58:00'),
-- AI 生成失败时尚无题目、开始时间；用户可以重新生成。
(2, 2, NULL, '前端', 'EASY', 'AI', 2, 0, NULL, 'GENERATION_FAILED',
 NULL, NULL, '2026-10-05 19:58:00');

INSERT INTO interview_question (id, interview_id, question_id, question_order, question_content, question_type, reference_answer, keywords, ai_model, score, status, created_at) VALUES
(1, 1, 1, 1, '请从数据结构、put 流程、扩容机制、JDK 8 的树化优化等方面解释 HashMap 的底层实现原理。', 'QUESTION_BANK', 'JDK 8 中 HashMap 底层为数组、链表和红黑树。', '数组,链表,红黑树,扩容', NULL, 88.0, 'EVALUATED', '2026-10-05 10:00:00'),
(2, 1, 2, 2, '请描述 Spring 中一个 Bean 从实例化到销毁的完整生命周期，并说明常用扩展点。', 'QUESTION_BANK', '实例化、依赖注入、初始化回调、BeanPostProcessor 与销毁回调。', '实例化,依赖注入,初始化,AOP', NULL, 76.0, 'EVALUATED', '2026-10-05 10:00:00'),
(3, 1, 3, 3, '请说明 == 与 equals() 在基本类型与引用类型上的行为差异，并解释 hashCode 与 equals 的约定。', 'QUESTION_BANK', '基本类型比较值，引用类型比较引用；equals 相等时 hashCode 必须相等。', '值比较,引用比较,hashCode,集合去重', NULL, 82.0, 'EVALUATED', '2026-10-05 10:00:00');

-- 初始化时复制完整评分快照；后续题库修改不会改变这份历史快照。
UPDATE interview_question iq
JOIN question q ON q.id = iq.question_id
SET iq.reference_answer = q.reference_answer, iq.keywords = q.keywords
WHERE iq.interview_id = 1;

INSERT INTO answer (id, interview_id, interview_question_id, user_id, answer_content, answer_time, ai_score, ai_feedback, ai_advantages, ai_weaknesses, ai_suggestion, status, created_at, updated_at) VALUES
(1, 1, 1, 2,
 'HashMap 底层是数组加链表，JDK 8 之后链表长度超过 8 会变成红黑树。put 的时候先算 key 的 hash 找到桶位置，冲突了就挂在链表后面，元素个数超过容量乘以 0.75 就扩容到两倍。线程不安全，并发要用 ConcurrentHashMap。',
 210, 88.0,
 '回答覆盖了核心数据结构与扩容机制，术语使用准确，能主动提到线程安全替代方案，是很好的加分项。',
 '["数据结构描述准确","主动提及树化阈值与负载因子","给出了并发场景替代方案"]',
 '["hash 计算的高低位异或细节未提及","树化还需要数组长度≥64 的前提条件","链表转红黑树的退化阈值 6 未说明"]',
 '建议补充 JDK 8 中 hash 扰动函数的作用（让高位参与运算减少碰撞），并说明为什么树化要求数组长度至少 64。',
 'EVALUATED', '2026-10-05 10:05:00', '2026-10-05 10:06:00'),
(2, 1, 2, 2,
 'Spring Bean 先走构造方法创建对象，然后注入属性，接着执行 Aware 回调和 BeanPostProcessor 前置方法，再走初始化方法比如 @PostConstruct，然后 BeanPostProcessor 后置处理，AOP 代理一般在这时候生成。容器关闭的时候执行销毁回调。',
 185, 76.0,
 '生命周期主线完整，顺序正确，能指出 AOP 代理的生成时机。但对具体扩展接口（如 InitializingBean 与 init-method 的先后）阐述不够细。',
 '["生命周期顺序完整正确","明确指出 AOP 代理生成时机","提到多种初始化回调方式"]',
 '["Aware 接口只提了名字没举例","未说明 @PostConstruct 与 afterPropertiesSet 的执行先后","缺少销毁回调的层次说明"]',
 '建议补充 @PostConstruct → afterPropertiesSet → init-method 的精确先后顺序，并举一个 ApplicationContextAware 的实际使用例子。',
 'EVALUATED', '2026-10-05 10:18:00', '2026-10-05 10:19:00'),
(3, 1, 3, 2,
 '== 基本类型比值，引用类型比地址。equals 默认也是比地址，String 重写之后比内容。重写 equals 必须重写 hashCode，不然两个对象 equals 相等但 hashCode 不等，放进 HashMap 的时候会被分到不同的桶里，去重就失效了。',
 150, 82.0,
 '概念辨析清晰，能用 HashMap 反例说明 hashCode 约定的必要性，逻辑推导到位。',
 '["概念边界清晰","用 HashMap 去重失效的反例论证","语言简洁"]',
 '["未提 Integer 缓存导致的 == 特例","缺少 equals 重写五原则（自反/对称/传递等）"]',
 '建议补充 Integer -128~127 缓存导致 == 误判的经典案例，加深对"值比较"与"地址比较"的辨析。',
 'EVALUATED', '2026-10-05 10:30:00', '2026-10-05 10:31:00');

INSERT INTO evaluation (id, interview_id, user_id, overall_score, professional_score, communication_score, logic_score, expression_score, knowledge_score, summary, strengths, weaknesses, suggestions, ai_model, created_at) VALUES
(1, 1, 2, 82.0, 85.0, 80.0, 82.0, 78.0, 84.0,
 '整体表现良好：三道 Java 基础题回答主线完整、术语准确，能够主动延伸到并发与框架实践，展现出扎实的课程项目积累。主要短板是细节颗粒度不足——多个知识点"答到了但没答透"，与中高级岗位要求的深度还有距离。',
 '["基础知识体系完整，HashMap/Spring/equals 三大高频考点主线全部覆盖","有主动延伸意识，能给出 ConcurrentHashMap 等工程替代方案","表达结构化，先主线后细节，沟通顺畅"]',
 '["知识点深度不足，多为概念级描述缺少底层细节（hash 扰动、回调顺序）","边界条件掌握不牢（树化的数组长度前提、Integer 缓存特例）","缺少代码级与生产级案例支撑观点"]',
 '["针对每个回答中 AI 指出的未提及点做专题补强，一周内重刷 HashMap 与 Spring 生命周期","阅读《Java 并发编程》前两章，把线程安全的回答从知道类名提升到能说原理","下次模拟面试选择 HARD 难度检验深度补强效果"]',
 'deepseek-chat', '2026-10-05 10:35:00');

INSERT INTO ai_call_log (id, user_id, interview_id, operation, model, prompt_tokens, completion_tokens, total_tokens, status, error_message, duration_ms, created_at) VALUES
(1, 2, 1, 'ANSWER_ANALYSIS', 'deepseek-chat', 486, 220, 706, 'SUCCESS', NULL, 3120, '2026-10-05 10:06:00'),
(2, 2, 1, 'ANSWER_ANALYSIS', 'deepseek-chat', 452, 205, 657, 'SUCCESS', NULL, 2860, '2026-10-05 10:19:00'),
(3, 2, 1, 'ANSWER_ANALYSIS', 'deepseek-chat', 398, 188, 586, 'SUCCESS', NULL, 2440, '2026-10-05 10:31:00'),
(4, 2, 1, 'EVALUATION', 'deepseek-chat', 1730, 512, 2242, 'SUCCESS', NULL, 5210, '2026-10-05 10:35:00'),
(5, 2, 2, 'QUESTION_GENERATION', 'deepseek-chat', 210, 0, 210, 'FAILED', 'API 调用超时（30s），本次生成失败，可重试', 30000, '2026-10-05 20:00:00');

COMMIT;
