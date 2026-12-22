# 接口探测证据

本目录只存放 **不含密钥** 的探测结果。

## 2026-12-18 已执行结果

### 百度菜品识别

| 测试图 | 结果 |
|---|---|
| 苹果（非菜品） | `"非菜"`，`has_calorie=false`，无 `calorie` |
| 口水鸡（真实菜品，[Pexels 测试图](https://www.pexels.com/photo/spicy-sichuan-chicken-with-sesame-and-scallions-38027763/)） | Top1 `口水鸡`，`probability=0.87474`，`calorie=160`；返回 5 个候选 |

**确认：**

- 返回字段：`name`、`probability`、`has_calorie`，当 `has_calorie=true` 时才有 `calorie`；
- **不返回** 蛋白质、碳水、脂肪；
- `calorie` 为字符串，按百度接口定义是每 100g 卡路里；后端需转 `Decimal`；
- 非菜品会返回 `"非菜"`，必须准备手动输入/搜索降级；
- 苹果图只验证了“非菜”路径，不能代表校园菜命中率。

证据：

- [baidu_probe_20261218_195226.json](baidu_probe_20261218_195226.json)
- [baidu_probe_20261218_195404.json](baidu_probe_20261218_195404.json)

### DeepSeek

- 配置的 Model：`deepseek-chat`；
- 接口返回的 Model：`deepseek-flash`；
- 最小对话返回：`OK`；
- 结论：Base URL / API Key / Model 均可调用。

证据：[llm_probe_20261218_195416.json](llm_probe_20261218_195416.json)

## 如何复测

```powershell
P:\Python\python.exe E:\食刻\tools\baidu_probe.py --image E:\食刻\data\probe\<图片>.jpg
P:\Python\python.exe E:\食刻\tools\llm_probe.py
```

脚本会读取 `.secrets/` 下的密钥文件，不会打印或保存 Key、Secret、access_token。

## 数据验收还要回答的问题

1. 百度控制台当前的免费额度/付费状态；
2. 20–30 张校园真实菜品的候选命中率和每 100g 热量误差；
3. 宏量营养素（蛋白质/碳水/脂肪）的独立数据源与版权/课程使用范围；
4. 食物库种子数据的抽样验收结果。

> 不要把 `.secrets/baidu.env`、`.secrets/llm.env` 的内容复制进本目录。密钥文件永远只放在 `.secrets/`。
