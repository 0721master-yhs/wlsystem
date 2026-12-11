# AI 能力底座使用说明（`AiAssistService`）

> 归属：唐鑫（软件工程师）｜落地补充：雍华松｜版本：v1.0（2026-12-10）
> 代码位置：`med-backend/src/main/java/com/med/module/ai/service/AiAssistService.java`

## 1. 为什么要有这个底座

任务卡约定：**智能能力只走一套服务**，其他人不各写一套调用。它统一解决四件事：

| 能力 | 方法 | 说明 |
|---|---|---|
| 提示词模板 | `prompt(capability, vars)` | 按场景取模板并填变量，模板集中在服务内维护 |
| 脱敏 | `mask(text)` / `digest(vars)` | 姓名、手机号、身份证号打码；留痕用 `digest` |
| 结果校验 | `guard(text)` / `sanitize(text)` | 去诊断性措辞、截断超长；`guard` 额外追加免责声明 |
| 调用留痕 | `record(...)` | 统一写 `ai_record`（能力、患者、脱敏摘要、输出、依据、耗时、状态、降级原因） |

## 2. 已登记场景

| capability | 使用方 | 模板要点 |
|---|---|---|
| `trendExplain` | F2-05 指标趋势解读 | 患者/分层/指标/达标率/最近值 → 趋势总结 + 随访建议 |
| `planSuggestion` | F3-03 计划建议（预留） | 分层/病种/预警/异常/依从性 → 间隔与方式建议 |
| `eduGenerate` | F7-02 宣教生成 | 患者/难度 → 200 字内宣教要点 |
| `adherenceAnalyze` | F5-04 依从性分析（预留） | 提醒确认率/漏服/停药 → 原因与沟通建议 |

新增场景：在 `AiAssistService.TEMPLATES` 里加一行即可，**不要**在业务模块里另写模板。

## 3. 调用范式

```java
// 1) 渲染提示词（变量自动脱敏）
String prompt = aiAssistService.prompt("eduGenerate",
        Map.of("patientName", patient.getName(), "difficulty", "BASIC"));

// 2) 生成结果（当前为规则/模板；接入大模型后替换 generate 实现即可）
String raw = mockTemplates.content("BASIC", aiAssistService.mask("患者：" + patient.getName()));

// 3) 校验 + 免责声明
String content = aiAssistService.guard(raw);

// 4) 留痕（返回 ai_record.id）
Long recordId = aiAssistService.record(
        "eduGenerate", patient.getId(),
        aiAssistService.digest(Map.of("patientId", patient.getId().toString())),
        content, "依据：患者档案 + 难度模板",
        costMs, "OK", null);
```

> 已有独立 `warning` 字段的接口（如趋势解读）用 `sanitize(...)`，避免免责声明重复。

## 4. 校验规则（`guard`）

1. **去诊断化**：`确诊为 / 诊断为 / 必须服用 / 立即停药 / 建议停药 / 开具处方` 一律替换为「建议由家庭医生进一步评估」；
2. **长度**：超过 800 字截断并加 `…`；
3. **免责**：结尾强制追加 `（智能生成 · 仅供参考，不构成诊断；执行前请人工确认）`；
4. **空结果**：返回「暂时无法生成内容，请稍后重试」+ 免责。

## 5. 脱敏规则（`mask`）

| 类型 | 规则 | 示例 |
|---|---|---|
| 手机号 | 保留前 3 后 4 | `13800001111` → `138****1111` |
| 身份证号 | 保留前 6 后 4 | `110101199001011234` → `110101**********1234` |
| 姓名 | 仅匹配「患者：张三」形式 | `患者：张**` → `患者：张**` |

> 只对「患者：」前缀的姓名打码，避免误伤正文里的普通词汇。

## 6. 留痕字段（`ai_record`）

| 字段 | 含义 |
|---|---|
| `capability` | 场景名（见第 2 节） |
| `patient_id` | 关联患者 |
| `input_digest` | 脱敏后的输入摘要（≤480 字） |
| `output` | 校验后的输出全文 |
| `basis` | 依据说明（供答辩/审计追溯） |
| `duration_ms` | 耗时 |
| `status` | `OK` / `DEGRADED`（未接模型时降级） |
| `degraded_reason` | 降级原因 |

查询示例：

```sql
SELECT id, capability, patient_id, status, duration_ms, LEFT(input_digest, 60)
FROM ai_record ORDER BY id DESC LIMIT 10;
```

## 7. 已接入情况

| 模块 | 状态 |
|---|---|
| F2-05 趋势解读 | ✅ 已接入（`sanitize` + `record`） |
| F7-02 宣教生成 | ✅ 已接入（`mask` + `guard` + `record`） |
| F3-03 计划建议 | ⬜ 规则引擎当前未调用底座，模板已登记，可后续切换 |
| F5-04 依从性分析 | ⬜ 同上 |

## 8. 接入大模型的预留点

- 仅需替换 `generate`（当前由调用方用规则/模板产生文本）为模型调用，其余校验/脱敏/留痕不变；
- `status` 由 `DEGRADED` 改为 `OK`，`degraded_reason` 置空；
- 模型超时/失败时写 `status=DEGRADED` + 原因，**不允许**把裸模型输出直接返回前端。
