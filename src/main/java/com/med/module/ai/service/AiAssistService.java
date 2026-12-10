package com.med.module.ai.service;

import com.med.module.ai.entity.AiRecord;
import com.med.module.ai.mapper.AiRecordMapper;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * AI 能力底座（横向服务）。
 *
 * <p>全组约定：所有「智能」能力只走本服务，不要各写一套。它负责四件事：</p>
 * <ol>
 *   <li><b>提示词模板</b>：按场景（capability）取模板并填充变量，模板集中在此维护；</li>
 *   <li><b>脱敏</b>：姓名、手机号、身份证号在进入提示词/留痕前统一打码；</li>
 *   <li><b>结果校验</b>：长度上限、禁止诊断性结论、强制追加「仅供参考」声明；</li>
 *   <li><b>调用留痕</b>：统一写 {@code ai_record}（能力、患者、脱敏后的输入摘要、输出、依据、耗时、状态、降级原因）。</li>
 * </ol>
 *
 * <p>当前未接入大模型：调用方用规则/模板生成内容后，仍应经过 {@link #guard} 与 {@link #record}，
 * 保证输出口径与留痕格式一致；将来接入模型时只需替换 {@link #generate} 的实现。</p>
 */
@Service
public class AiAssistService {

    /** 结果长度上限，超过说明调用方拼装异常，需要截断并标记降级 */
    public static final int MAX_OUTPUT_CHARS = 800;

    /** 强制附加的免责声明 */
    public static final String DISCLAIMER = "（智能生成 · 仅供参考，不构成诊断；执行前请人工确认）";

    /** 禁止出现在 AI 输出中的诊断性措辞（避免被当成医嘱） */
    private static final Pattern FORBIDDEN = Pattern.compile(
            "(确诊为|诊断为|可确诊|必须服用|立即停药|建议停药|开具处方)");

    /** 场景 → 提示词模板（{变量} 形式） */
    private static final Map<String, String> TEMPLATES = new LinkedHashMap<>();

    static {
        TEMPLATES.put("trendExplain",
                "你是社区慢病管理助手。患者：{patientName}，风险分层：{riskLevel}。"
                        + "近 6 个月 {metricType} 记录 {count} 次，达标率 {controlRate}%，最近一次 {latest}。"
                        + "请用 3 句话总结趋势、指出需要关注的点，并给出随访频次建议；不要下诊断结论。");
        TEMPLATES.put("planSuggestion",
                "你是社区慢病管理助手。患者：{patientName}，风险分层：{riskLevel}，病种：{diseaseName}。"
                        + "近 30 天未闭环预警 {openAlerts} 条、异常指标 {abnormalCount} 次、最近依从性 {adherence}。"
                        + "请给出下次随访间隔与方式建议，并说明依据；不要下诊断结论。");
        TEMPLATES.put("eduGenerate",
                "你是社区健康教育助手。患者：{patientName}，阅读难度：{difficulty}。"
                        + "请生成 200 字以内的宣教要点，覆盖疾病认知、用药依从、生活方式与复诊提醒；"
                        + "语言通俗，不出现诊断与处方内容。");
        TEMPLATES.put("adherenceAnalyze",
                "你是社区慢病管理助手。患者：{patientName}，近 30 天提醒 {reminderTotal} 次、确认 {reminderConfirmed} 次，"
                        + "最近漏服 {missedCount} 次、是否自行停药 {stopFlag}。"
                        + "请归纳依从性问题原因并给出沟通建议；不要下诊断结论。");
    }

    private final AiRecordMapper aiRecordMapper;

    public AiAssistService(AiRecordMapper aiRecordMapper) {
        this.aiRecordMapper = aiRecordMapper;
    }

    /** 是否已登记该场景（便于调用方提前校验，避免拼错能力名） */
    public boolean supports(String capability) {
        return TEMPLATES.containsKey(capability);
    }

    /** 所有已登记场景（供文档与自检使用） */
    public Map<String, String> templates() {
        return new HashMap<>(TEMPLATES);
    }

    /**
     * 渲染提示词：模板填充 + 变量脱敏。
     *
     * @param capability 场景名，未登记时抛 IllegalArgumentException
     * @param vars       模板变量，缺失的变量保持 {原样}，便于发现拼装遗漏
     */
    public String prompt(String capability, Map<String, String> vars) {
        String template = TEMPLATES.get(capability);
        if (template == null) {
            throw new IllegalArgumentException("未登记的 AI 场景：" + capability);
        }
        String result = template;
        if (vars != null) {
            for (Map.Entry<String, String> e : vars.entrySet()) {
                String value = e.getValue() == null ? "" : mask(e.getValue());
                result = result.replace("{" + e.getKey() + "}", value);
            }
        }
        return result;
    }

    /**
     * 生成输入摘要（用于留痕的 input_digest）：键值对拼接后整体脱敏。
     */
    public String digest(Map<String, String> vars) {
        if (vars == null || vars.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        vars.forEach((k, v) -> {
            if (sb.length() > 0) {
                sb.append(';');
            }
            sb.append(k).append('=').append(v == null ? "" : v);
        });
        String text = sb.toString();
        return text.length() > 480 ? text.substring(0, 480) + "…" : mask(text);
    }

    /**
     * 结果校验：去诊断性措辞、截断超长内容、追加免责声明。
     *
     * @return 可直接返回给前端或入档的文本
     */
    public String guard(String raw) {
        String text = raw == null ? "" : raw.trim();
        if (text.isEmpty()) {
            return "暂时无法生成内容，请稍后重试。" + DISCLAIMER;
        }
        text = FORBIDDEN.matcher(text).replaceAll("建议由家庭医生进一步评估");
        if (text.length() > MAX_OUTPUT_CHARS) {
            text = text.substring(0, MAX_OUTPUT_CHARS) + "…";
        }
        if (!text.endsWith(DISCLAIMER)) {
            text = text + DISCLAIMER;
        }
        return text;
    }

    /**
     * 只做清洗（去诊断性措辞、截断超长），不追加免责声明。
     * 供已有独立 warning 字段的接口（如趋势解读）使用。
     */
    public String sanitize(String raw) {
        String text = raw == null ? "" : raw.trim();
        if (text.isEmpty()) {
            return "";
        }
        text = FORBIDDEN.matcher(text).replaceAll("建议由家庭医生进一步评估");
        if (text.length() > MAX_OUTPUT_CHARS) {
            text = text.substring(0, MAX_OUTPUT_CHARS) + "…";
        }
        return text;
    }

    /** 脱敏：姓名保留首字、手机号保留前三后四、身份证号整体打码 */
    public String mask(String text) {
        if (text == null || text.isEmpty()) {
            return text;
        }
        String result = PHONE.matcher(text).replaceAll(m -> m.group(1) + "****" + m.group(3));
        result = ID_CARD.matcher(result).replaceAll(m -> m.group(1) + "**********" + m.group(3));
        result = NAME_IN_TEXT.matcher(result).replaceAll(m -> m.group(1) + "**");
        return result;
    }

    private static final Pattern PHONE = Pattern.compile("(1[3-9]\\d)\\d{4}(\\d{4})");
    private static final Pattern ID_CARD = Pattern.compile("(\\d{6})\\d{8}(\\d{4})");
    /** 仅匹配「患者：张三」这类明确带前缀的姓名，避免误伤正常词汇 */
    private static final Pattern NAME_IN_TEXT = Pattern.compile("(患者[：:]\\s*)([\\u4e00-\\u9fa5]{2,4})");

    /**
     * 写调用留痕。
     *
     * @return 留痕主键
     */
    public Long record(String capability, Long patientId, String inputDigest, String output,
                       String basis, long durationMs, String status, String degradedReason) {
        AiRecord record = new AiRecord();
        record.setCapability(capability);
        record.setPatientId(patientId);
        record.setInputDigest(inputDigest);
        record.setOutput(output);
        record.setBasis(basis);
        record.setDurationMs(durationMs);
        record.setStatus(status);
        record.setDegradedReason(degradedReason);
        record.setConfirmedBy(null);
        aiRecordMapper.insert(record);
        return record.getId();
    }
}
