# Travel Agent 开发指南

## 项目目标

这是一个支持自然语言、多轮调整和约束校验的旅行规划后端。首版提供：

- 关键信息不足时返回追问，而不是猜测默认值；
- 预算或日期等约束无解时返回明确原因；
- 生成行程后由 Evaluator 校验预算、日期和时间冲突；
- 用户说“第二天太赶”“不想去博物馆”等内容时，仅替换受影响的天；
- 可选 Spring AI/DeepSeek（OpenAI 兼容协议）规划器；未配置模型时自动使用本地规则规划器；
- Spring AI Tool Calling：通过美团旅行 Skill 推荐景点并查询往返交通与住宿，通过高德核验 POI、规划路线和查询天气，并由 Java 计算核心预算；
- 项目预算只统计往返交通和住宿，其他费用不计入预算；
- MySQL + MyBatis 持久化计划、每日行程项和对话消息。

## 目录结构

```text
src/main/java/com/example/travelagent
├── controller       REST API
├── service          业务编排（impl 为实现）
├── mapper           MyBatis Mapper 接口
├── ai               Planner / Evaluator Agent
├── domain           实体、枚举和规划领域对象
├── dto              请求与响应对象
├── integration      外部天气、地点服务客户端
├── config            配置
└── exception         统一异常处理
```

## 本地启动

1. 使用 JDK 21。
2. 如果使用本机MySQL，确认数据库已经启动；如果使用Docker，再执行 `docker compose up -d`。
3. 安装 Node.js 18 或更高版本，并确认可以执行 `node --version` 和 `npx --version`。
4. 在 `application-local.yml` 中填写美团开发者 Token。
5. 启动应用：`mvn spring-boot:run`。
6. 健康检查：`GET http://localhost:8080/actuator/health`。

默认不开启大模型，应用会使用可预测的本地规则规划器。启用 Spring AI/DeepSeek 时设置：

```text
TRAVEL_AI_ENABLED=true
SPRING_AI_MODEL_CHAT=openai
SPRING_AI_OPENAI_BASE_URL=https://api.deepseek.com
OPENAI_API_KEY=你的DeepSeek密钥
OPENAI_MODEL=deepseek-v4-pro
```

美团旅行 Skill 与 Tool Calling 流程见 `docs/TOOL_CALLING.md`。高德接入及 Key 填写位置见 `docs/AMAP_INTEGRATION.md`。

## 主要接口

- `POST /api/v1/travel-plans`：创建方案；信息不足时会带着 `planId` 返回追问。
- `POST /api/v1/travel-plans/{planId}/adjustments`：自然语言补充条件或调整方案。
- `GET /api/v1/travel-plans/{planId}`：读取最新方案。

创建示例：

```json
{
  "sessionId": "demo-session",
  "message": "从上海去杭州，想轻松一点，喜欢美食和自然",
  "origin": "上海",
  "destination": "杭州",
  "startDate": "2026-10-01",
  "endDate": "2026-10-03",
  "budget": 5000,
  "travelers": 2,
  "interests": ["美食", "自然"],
  "pace": "RELAXED",
  "restrictions": ["不去酒吧"]
}
```

调整示例：

```json
{
  "message": "第二天太赶了，而且我不想去博物馆"
}
```
