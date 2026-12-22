# 食刻 v0.1 技术定稿包 · 文件索引

本目录是「食刻」v0.1 的技术定稿与实施记录。

| 文件 | 用途 | 主要读者 |
|---|---|---|
| [食刻_v0.1技术定稿包.md](食刻_v0.1技术定稿包.md) | 主文档：边界、架构、技术选型、计算口径、页面、迭代、分工、环境 | 全员 |
| [Iteration0-实施记录.md](Iteration0-实施记录.md) | Iteration 0 实施范围、运行方式、测试结果、截图 | 全员 |
| [../团队开发指南.md](../团队开发指南.md) | 组员接手框架、分工、分支、提 PR 指南 | 全员 |
| [openapi.yaml](openapi.yaml) | 接口契约（OpenAPI 3.0.3） | 后端 / 前端 / 评审 |
| [schema.sql](schema.sql) | 数据库 DDL 设计稿（MySQL 8.0） | 后端 / 数据验收 |
| [templates/food_library_template.csv](templates/food_library_template.csv) | 食物库种子数据模板 | 数据验收 |
| [templates/eval_set_template.csv](templates/eval_set_template.csv) | 评测集标注模板 | 数据验收 |
| [templates/baidu.env.example](templates/baidu.env.example) | 百度密钥文件模板 | 数据验收 / 后端 |
| [templates/llm.env.example](templates/llm.env.example) | LLM 密钥文件模板 | 后端 |
| [evidence/README.md](evidence/README.md) | 百度/LLM 探测结果说明与存放位置 | 数据验收 |
| [screenshots/](screenshots/) | 当前 H5 页面截图 | 评审 |
| [../../apps/server/README.md](../../apps/server/README.md) | 后端启动与接口说明 | 后端 |
| [../../apps/web/README.md](../../apps/web/README.md) | Web H5 启动说明 | 前端 |
| [../../tools/baidu_probe.py](../../tools/baidu_probe.py) | 百度菜品识别字段探测脚本 | 后端 / 数据验收 |
| [../../tools/llm_probe.py](../../tools/llm_probe.py) | LLM 连通性探测脚本 | 后端 |
| [../../dev-env/README.md](../../dev-env/README.md) | 本地 JDK/MySQL/Redis 环境说明 | 全员 |

## 评审重点

- **需求评审组**：第 0、1、9、10 节；确认“不做清单”、Web 优先、单轮 AI、无管理后台。
- **数据验收组**：第 4、6、8 节；确认营养数据来源、字段、抽样规则、评测集标注方式。
- **技术评审**：第 2、3、5、6 节；确认 Java 21 + Spring Boot 3.5.x + MySQL 8 + Redis 8 + uni-app H5。
- **已确认的课程约束**：不必须微信小程序/App；允许代码由 AI 全权编写；不需要个人代码贡献证明。

## 已完成

- 技术定稿包、接口契约、DDL、页面与迭代计划；
- 百度 Key/Secret 已就位并完成真实菜品探测；苹果图验证了“非菜”降级路径；
- DeepSeek Key 已就位并完成最小连通性验证；
- **Iteration 0 已完成**：后端 + Web H5 骨架、Flyway 迁移、JWT 登录/注册/退出、记录列表、mock 适配、测试与浏览器联调；
- 结论：百度只返回每 100g 热量，不返回蛋白质/碳水/脂肪。

## 当前待办/阻塞项

1. 数据验收组确认**宏量营养素数据源**（v0.5 的硬前置，不建议晚于 Iteration 2 开始）。
2. 提供 20–30 张校园真实菜品照片并标注评测集。
3. 确认百度控制台当前免费额度/付费状态（用于设置识别上限）。
4. Iteration 1：手动记录 CRUD、食物库搜索、识别候选、用户确认、后端重算。

## 注意

- `.secrets/` 中的任何内容都不要提交到 Git，也不要发在群聊/聊天记录里。
- 本包中的营养数据模板为空表头，**不包含任何由 AI 凭印象生成的营养数值**。
- 当前后端端口为 `8081`（`8080` 已被本机另一个 Tomcat 占用），前端 H5 开发端口为 `5173`。
