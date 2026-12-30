# InterviewAI · 智能模拟面试平台

InterviewAI 面向准备技术面试的求职者。你可以从题库按岗位和难度抽题，也可以让 DeepSeek 根据简历中的技能和项目经历出题。完成文字作答后，系统生成五维评估报告，并把本次成绩加入历史趋势图。

**Java 17 · Spring Boot 4 · MyBatis-Plus · MySQL 8 · Vue 3 · DeepSeek API**

[本地运行](#本地运行) · [关键设计](#关键设计) · [测试与构建](#测试与构建) · [源码导航](#源码导航)

## 一次面试如何进行

1. **准备简历**　录入专业技能、工作经历和项目经验。也可以不关联简历，直接按岗位练习。
2. **创建面试**　选择岗位、难度和题量。题库模式从启用的题目中随机抽取，AI 模式每场生成 1–5 道题。
3. **逐题作答**　提交文字回答，查看已答进度。每场面试单独保存题干、参考答案和关键词，方便之后按原题复盘。
4. **查看反馈**　完成面试后主动生成评估，查看综合分、优势、薄弱点和改进建议。报告支持导出为 TXT，历史成绩可按时间查看。

评估涵盖专业能力、逻辑能力、知识掌握、沟通和表达。评分只依据书面回答，无法反映语速、语气或现场表现。

## 关键设计

### 如何避免重复出题和长时间持锁

后端把 AI 出题拆成两个短事务。第一个事务使用 `SELECT … FOR UPDATE` 锁定面试记录并标记为生成中，提交后再请求模型。第二个事务复核状态，写入题目快照并开始面试。等待模型响应期间无需一直持有数据库行锁。

```mermaid
stateDiagram-v2
    [*] --> CREATED
    CREATED --> IN_PROGRESS : 题库抽题
    CREATED --> GENERATING : AI 出题
    GENERATING --> IN_PROGRESS : 校验通过并保存快照
    GENERATING --> GENERATION_FAILED : 出题失败或服务重启
    GENERATION_FAILED --> GENERATING : 用户重试
    IN_PROGRESS --> FINISHED : 完成面试
```

当前恢复逻辑面向单实例部署。服务重启后，仍处于生成中的面试会被标记为失败，用户可手动重试。

### 如何处理模型输出

- **出题**　将岗位、难度、题量和可选简历组织成 JSON。后端校验返回字段及题量，并忽略大小写和空白差异检测重复题干。
- **评估**　按题目快照匹配用户回答，检查作答完整性和评分范围。已有报告直接返回，数据库通过唯一约束限制每场面试只保存一份报告。
- **调用统计**　管理员可查看出题和评估的调用状态、模型、Token 用量、耗时及错误信息。日志写入失败会产生告警，已取得的模型结果仍可继续处理。

### 数据与权限

系统使用 JWT 认证，后端校验资源归属和管理员角色。密码使用 BCrypt 哈希，邮箱使用 AES-256-GCM 加密，并通过 HMAC-SHA256 摘要支持查重。

MySQL 中的 8 张业务表分别保存用户、简历、题库、面试、题目快照、回答、评估和调用日志。回答发生增删改时，3 个触发器调用同一存储过程重算已答题数。两个视图分别汇总面试概况和 AI 调用指标。

## 本地运行

准备 JDK 17、MySQL 8、Node.js 22.12+ 和 npm。项目包含 Maven Wrapper。以下命令以 Windows PowerShell 为例。

### 1. 获取代码

```powershell
git clone https://github.com/springbank-bot/InterviewAI.git
Set-Location InterviewAI
```

### 2. 初始化本地数据库

在项目根目录执行 `mysql -u root -p`，登录后在 MySQL 客户端运行以下命令。请使用全新的本地数据库，已有同名业务表时不要重复导入。

```sql
SOURCE 01_schema.sql;
-- 可选，仅用于本地体验题库、演示账号和示例面试
SOURCE 02_seed.sql;
EXIT;
```

> [!WARNING]
> 种子脚本包含公开的演示账号及密码。不要将其导入对外开放的环境。若跳过种子脚本，新库没有预置题目或管理员账号。

### 3. 配置后端

在 IDEA 的运行配置或启动后端的终端中设置以下环境变量。默认数据库为 `localhost:3306/interview_ai`，默认用户为 `root`。如需调整，可设置 `SPRING_DATASOURCE_URL` 和 `SPRING_DATASOURCE_USERNAME`。启动账户需要创建或更新视图、存储过程、触发器和表结构的权限。

| 环境变量 | 用途 | 配置要求 |
| --- | --- | --- |
| `DB_PASSWORD` | MySQL 连接 | 本地数据库账户密码 |
| `JWT_SECRET` | JWT 签名 | 至少 32 个随机字节，使用 Base64 编码 |
| `EMAIL_ENCRYPTION_KEY` | 邮箱加密和查重 | 恰好 32 个随机字节，使用 Base64 编码 |
| `DEEPSEEK_API_KEY` | AI 出题和评估 | 有效的 DeepSeek API 密钥 |

首次配置时，可分别运行两次以下命令生成两个独立密钥。把结果存入本地安全配置，不要提交到 Git。请妥善备份邮箱密钥，已有加密数据时直接更换密钥会导致历史邮箱无法解密。

```powershell
node -e "console.log(require('node:crypto').randomBytes(32).toString('base64'))"
```

### 4. 启动应用

在项目根目录启动后端。

```powershell
.\mvnw.cmd spring-boot:run
```

在项目根目录另开一个终端启动前端。

```powershell
Set-Location frontend
npm ci
npm run dev
```

打开 Vite 输出的本地地址。开发服务器将 `/api` 请求转发至 `http://localhost:8080`。导入示例数据后，可以先注册普通账号，从题库开始一场练习。

> [!NOTE]
> AI 出题会向 DeepSeek 发送岗位、难度及所选简历中的相关内容。生成评估会发送题目和回答等信息，并可能产生 API 费用。体验时建议使用虚构简历，避免填写联系方式或未公开的项目资料。

## 测试与构建

在项目根目录执行以下命令。

```powershell
.\mvnw.cmd test
npm --prefix frontend run build
```

后端使用 JUnit、Spring Boot Test 和 H2，覆盖权限拦截、题目生成校验、面试流程、评估和数据库迁移等逻辑。MySQL 专用触发器和存储过程需在 MySQL 环境中另行验证。前端构建前需先完成 `npm ci`。

## 源码导航

| 想了解的内容 | 入口 |
| --- | --- |
| 面试状态与事务边界 | [InterviewService](src/main/java/com/jtlee/interview_ai/service/InterviewService.java) |
| 提示词与结构化校验 | [AiQuestionGenerationService](src/main/java/com/jtlee/interview_ai/service/AiQuestionGenerationService.java) · [EvaluationService](src/main/java/com/jtlee/interview_ai/service/EvaluationService.java) |
| 模型请求和调用记录 | [DeepSeekService](src/main/java/com/jtlee/interview_ai/service/DeepSeekService.java) · [AiCallLogService](src/main/java/com/jtlee/interview_ai/service/AiCallLogService.java) |
| 数据模型与初始化 | [建表脚本](01_schema.sql) · [示例数据](02_seed.sql) · [启动迁移](src/main/java/com/jtlee/interview_ai/config/) |
| 页面和图表 | [Vue 页面](frontend/src/views/) · [组件](frontend/src/components/) |
| 自动化测试 | [后端测试](src/test/java/com/jtlee/interview_ai/) |
