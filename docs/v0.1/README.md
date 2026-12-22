# 食刻 v0.1 技术定稿包 · 文件索引

本目录是「食刻」在开始编码前的技术定稿材料。先评审，再进入 Iteration 0。

| 文件 | 用途 | 主要读者 |
|---|---|---|
| [食刻_v0.1技术定稿包.md](食刻_v0.1技术定稿包.md) | 主文档：边界、架构、技术选型、计算口径、页面、迭代、分工、环境 | 全员 |
| [openapi.yaml](openapi.yaml) | 接口契约（OpenAPI 3.0.3） | 后端 / 前端 / 评审 |
| [schema.sql](schema.sql) | 数据库 DDL 设计稿（MySQL 8.0） | 后端 / 数据验收 |
| [templates/food_library_template.csv](templates/food_library_template.csv) | 食物库种子数据模板 | 数据验收 |
| [templates/eval_set_template.csv](templates/eval_set_template.csv) | 评测集标注模板 | 数据验收 |
| [templates/baidu.env.example](templates/baidu.env.example) | 百度密钥文件模板 | 数据验收 / 后端 |
| [templates/llm.env.example](templates/llm.env.example) | LLM 密钥文件模板 | 后端 |
| [evidence/README.md](evidence/README.md) | 百度/LLM 探测结果说明与存放位置 | 数据验收 |
| [../../tools/baidu_probe.py](../../tools/baidu_probe.py) | 百度菜品识别字段探测脚本 | 后端 / 数据验收 |
| [../../tools/llm_probe.py](../../tools/llm_probe.py) | LLM 连通性探测脚本 | 后端 |
| [../../dev-env/README.md](../../dev-env/README.md) | 本地 JDK/MySQL/Redis 环境说明 | 全员 |

## 评审重点

- **需求评审组**：第 0、1、9、10 节；确认“不做清单”、Web 优先、单轮 AI、无管理后台。
- **数据验收组**：第 4、6、8 节；确认营养数据来源、字段、抽样规则、评测集标注方式。
- **技术评审**：第 2、3、5、6 节；确认 Java 21 + Spring Boot 3.5.x + MySQL 8 + Redis 8 + uni-app H5。
- **课程要求核对**：是否必须微信小程序；是否允许代码由 AI 全权编写；是否需要个人贡献证明。

## 已完成

- 百度 Key/Secret 已就位并完成真实菜品探测；苹果图验证了“非菜”降级路径；
- DeepSeek Key 已就位并完成最小连通性验证；
- 结论：百度只返回每 100g 热量，不返回蛋白质/碳水/脂肪。

## 当前待办/阻塞项

1. 确认课程是否要求微信小程序 / 个人代码。
2. 数据验收组确认**宏量营养素数据源**（v0.5 的硬前置，不建议晚于 Iteration 2 开始）。
3. 提供 20–30 张校园真实菜品照片并标注评测集。
4. 确认百度控制台当前免费额度/付费状态（用于设置识别上限）。
5. 提供真实菜品照片用于后续识别效果评测；苹果图只验证了“非菜”降级路径。

## 注意

- `.secrets/` 中的任何内容都不要提交到 Git，也不要发在群聊/聊天记录里。
- 本包中的营养数据模板为空表头，**不包含任何由 AI 凭印象生成的营养数值**。
