package com.med.module.patient.service;

import com.med.common.BizException;
import com.med.common.CsvUtils;
import com.med.common.ResultCode;
import com.med.module.patient.dto.CreatePatientRequest;
import com.med.module.patient.dto.PatientQuery;
import com.med.module.patient.mapper.PatientMapper;
import com.med.module.patient.vo.DoctorBriefVO;
import com.med.module.patient.vo.ImportResultVO;
import com.med.module.patient.vo.PatientVO;
import com.med.module.patient.vo.TeamRiskSummaryVO;
import com.med.module.system.vo.DiseaseOption;
import com.med.security.DataScope;
import com.med.security.DataScopes;
import com.med.security.LoginUser;
import com.med.security.UserContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 患者批量导入与报表导出（F1-06 导入导出）。
 *
 * <p>格式统一用 CSV（UTF-8 + BOM）：Excel 能直接打开与另存，服务端不需要引入
 * POI/XMLBeans 这类体积大、版本敏感的依赖，离线构建也不受影响。
 *
 * <p>导入策略：先逐行校验、全部通过才写库。任一行有错就整批不导入并把明细还给用户，
 * 避免"导了一半"留下无人负责的脏数据。
 */
@Service
public class PatientTransferService {

    private static final Logger log = LoggerFactory.getLogger(PatientTransferService.class);

    /** 单次导入上限：再多就该走接口或分批，别指望一个文件塞一年 */
    public static final int IMPORT_LIMIT = 500;

    /** 单次导出上限，与审计导出保持一致 */
    public static final int EXPORT_LIMIT = 5000;

    private static final List<String> TEMPLATE_HEADERS = List.of(
            "姓名", "性别", "出生日期", "居住地址", "签约医生工号", "风险分层", "是否签约", "病种编码");

    private static final List<String> TEMPLATE_NOTES = List.of(
            "# 说明：本行删掉即可。出生日期写 1958-05-12；签约医生工号见「基础数据 → 医生」；"
                    + "病种编码用 HYP / T2DM / COPD / CHD / STROKE，多个用竖线 | 分开；是否签约填 是 或 否");

    private static final List<String> TEMPLATE_SAMPLE = List.of(
            "（示例）张三", "男", "1958-05-12", "幸福社区 3 号楼 2 单元 401", "D001", "中危", "是", "HYP|T2DM");

    /** 导出明细的列，顺序与前端列表一致 */
    private static final List<String> EXPORT_HEADERS = List.of(
            "档案号", "姓名", "性别", "年龄", "出生日期", "居住地址",
            "签约医生", "所属团队", "风险分层", "是否签约", "状态", "病种", "建档时间");

    /** 风险分层取值，顺序即导出排序 */
    private static final List<String> RISK_LEVELS = List.of("极高危", "高危", "中危", "低危");

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final PatientMapper patientMapper;
    private final PatientService patientService;

    public PatientTransferService(PatientMapper patientMapper, PatientService patientService) {
        this.patientMapper = patientMapper;
        this.patientService = patientService;
    }

    // ---------------- 模板 ----------------

    /** 导入模板：表头 + 说明行 + 示例行（导入时跳过 # 与「（示例）」开头的行） */
    public byte[] template() {
        List<List<?>> rows = new ArrayList<>();
        rows.add(TEMPLATE_HEADERS);
        rows.add(TEMPLATE_NOTES);
        rows.add(TEMPLATE_SAMPLE);
        return CsvUtils.toBytes(rows);
    }

    // ---------------- 导入 ----------------

    /**
     * 解析并导入患者档案。
     *
     * <p>整个方法在一个事务里：任何一行写库失败都会整体回滚，
     * 不会出现"成功 37 条、失败 1 条但不知道是哪条"的局面。
     */
    @Transactional(rollbackFor = Exception.class)
    public ImportResultVO importPatients(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BizException(ResultCode.PARAM_ERROR.code(), "请选择要导入的 CSV 文件");
        }
        String filename = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        if (!filename.toLowerCase().endsWith(".csv")) {
            throw new BizException(ResultCode.PARAM_ERROR.code(),
                    "目前只支持 CSV：用 Excel 打开模板后「另存为 → CSV UTF-8（逗号分隔）」");
        }

        String text;
        try {
            text = new String(file.getBytes(), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new BizException(ResultCode.PARAM_ERROR.code(), "文件读取失败，请重新上传");
        }

        List<List<String>> rows = CsvUtils.parse(text);
        if (rows.size() < 2) {
            throw new BizException(ResultCode.PARAM_ERROR.code(), "文件里没有数据行");
        }
        List<String> header = rows.get(0);
        if (header.isEmpty() || !header.get(0).contains("姓名")) {
            throw new BizException(ResultCode.PARAM_ERROR.code(),
                    "第一行应为表头，请下载最新模板后再填写");
        }

        List<List<String>> dataRows = new ArrayList<>();
        List<Integer> rowNos = new ArrayList<>();
        for (int i = 1; i < rows.size(); i++) {
            List<String> row = rows.get(i);
            String first = row.isEmpty() ? "" : row.get(0).trim();
            if (first.isEmpty() || first.startsWith("#") || first.startsWith("（示例）")) {
                continue;
            }
            dataRows.add(row);
            rowNos.add(i + 1);
        }
        if (dataRows.isEmpty()) {
            throw new BizException(ResultCode.PARAM_ERROR.code(), "文件里没有可导入的数据行");
        }
        if (dataRows.size() > IMPORT_LIMIT) {
            throw new BizException(ResultCode.PARAM_ERROR.code(),
                    "单次最多导入 " + IMPORT_LIMIT + " 行，当前 " + dataRows.size() + " 行，请分批导入");
        }

        // 先把医生工号、病种编码一次性查出来，避免逐行查库
        Set<String> doctorNos = new LinkedHashSet<>();
        Set<String> diseaseCodes = new LinkedHashSet<>();
        for (List<String> row : dataRows) {
            doctorNos.add(cell(row, 4).trim().toUpperCase());
            for (String code : splitCodes(cell(row, 7))) {
                diseaseCodes.add(code);
            }
        }
        doctorNos.remove("");
        diseaseCodes.remove("");

        Map<String, DoctorBriefVO> doctorMap = new HashMap<>();
        if (!doctorNos.isEmpty()) {
            for (DoctorBriefVO d : patientMapper.selectDoctorsByNos(new ArrayList<>(doctorNos))) {
                doctorMap.put(d.getDoctorNo().toUpperCase(), d);
            }
        }
        Map<String, Long> diseaseMap = new HashMap<>();
        if (!diseaseCodes.isEmpty()) {
            for (DiseaseOption d : patientMapper.selectDiseasesByCodes(new ArrayList<>(diseaseCodes))) {
                diseaseMap.put(d.getDiseaseCode().toUpperCase(), d.getId());
            }
        }

        LoginUser user = UserContext.require();
        DataScope scope = DataScopes.of(user);
        List<CreatePatientRequest> requests = new ArrayList<>();
        ImportResultVO result = new ImportResultVO();
        result.setTotal(dataRows.size());
        List<ImportResultVO.Row> errors = new ArrayList<>();
        Set<String> seenKey = new LinkedHashSet<>();

        for (int i = 0; i < dataRows.size(); i++) {
            List<String> row = dataRows.get(i);
            int rowNo = rowNos.get(i);
            String name = cell(row, 0).trim();
            List<String> rowErrors = new ArrayList<>();

            if (name.isEmpty()) {
                rowErrors.add("姓名不能为空");
            } else if (name.length() > 32) {
                rowErrors.add("姓名不能超过 32 个字符");
            }

            String gender = cell(row, 1).trim();
            if (!"男".equals(gender) && !"女".equals(gender)) {
                rowErrors.add("性别只能填「男」或「女」，当前是「" + gender + "」");
            }

            LocalDate birthday = null;
            String birthdayText = cell(row, 2).trim();
            if (!birthdayText.isEmpty()) {
                birthday = parseDate(birthdayText);
                if (birthday == null) {
                    rowErrors.add("出生日期格式不对（应为 1958-05-12）：" + birthdayText);
                } else if (!birthday.isBefore(LocalDate.now())) {
                    rowErrors.add("出生日期必须早于今天");
                }
            }

            String address = cell(row, 3).trim();
            if (address.isEmpty()) {
                rowErrors.add("居住地址不能为空");
            } else if (address.length() > 128) {
                rowErrors.add("居住地址不能超过 128 个字符");
            }

            String doctorNo = cell(row, 4).trim().toUpperCase();
            DoctorBriefVO doctor = doctorNo.isEmpty() ? null : doctorMap.get(doctorNo);
            if (doctorNo.isEmpty()) {
                rowErrors.add("签约医生工号不能为空");
            } else if (doctor == null) {
                rowErrors.add("签约医生工号「" + doctorNo + "」不存在");
            } else if (!"在岗".equals(doctor.getStatus())) {
                rowErrors.add("签约医生「" + doctor.getName() + "」不在岗");
            } else if (scope == DataScope.TEAM
                    && !doctor.getTeamName().equals(user.team())) {
                rowErrors.add("签约医生「" + doctor.getName() + "」属于「" + doctor.getTeamName()
                        + "」，你只能给本团队（" + user.team() + "）建档");
            }

            String riskLevel = cell(row, 5).trim();
            if (riskLevel.isEmpty()) {
                riskLevel = "低危";
            } else if (!RISK_LEVELS.contains(riskLevel)) {
                rowErrors.add("风险分层只能是 低危/中危/高危/极高危，当前是「" + riskLevel + "」");
            }

            Integer signFlag = parseSign(cell(row, 6).trim());
            if (signFlag == null) {
                rowErrors.add("是否签约只能填「是」或「否」");
            }

            List<Long> diseaseIds = new ArrayList<>();
            for (String code : splitCodes(cell(row, 7))) {
                Long id = diseaseMap.get(code);
                if (id == null) {
                    rowErrors.add("病种编码「" + code + "」不存在");
                } else {
                    diseaseIds.add(id);
                }
            }

            // 文件内部重复：同名同生日只能出现一次
            if (birthday != null) {
                String key = name + "|" + birthday;
                if (!seenKey.add(key)) {
                    rowErrors.add("与文件中前面某行重名同生日，疑似重复");
                } else if (patientMapper.countSamePerson(name, birthday) > 0) {
                    rowErrors.add("系统里已有同名同生日的档案");
                }
            }

            if (!rowErrors.isEmpty()) {
                errors.add(new ImportResultVO.Row(rowNo, name, String.join("；", rowErrors)));
                continue;
            }

            CreatePatientRequest req = new CreatePatientRequest();
            req.setName(name);
            req.setGender(gender);
            req.setBirthday(birthday);
            req.setAddress(address);
            req.setDoctorId(doctor.getId());
            req.setRiskLevel(riskLevel);
            req.setSignFlag(signFlag);
            req.setDiseaseIds(diseaseIds);
            requests.add(req);
        }

        if (!errors.isEmpty()) {
            result.setFailed(errors.size());
            result.setCommitted(false);
            result.setErrors(errors.size() > 50 ? errors.subList(0, 50) : errors);
            result.setMessage("有 " + errors.size() + " 行没通过校验，整批未导入；改完再传一次");
            return result;
        }

        Set<String> patientNos = new LinkedHashSet<>();
        for (CreatePatientRequest req : requests) {
            PatientVO vo = patientService.create(req);
            patientNos.add(vo.getPatientNo());
        }
        result.setImported(requests.size());
        result.setFailed(0);
        result.setCommitted(true);
        result.setMessage("导入成功 " + requests.size() + " 条");
        log.info("患者批量导入完成：{} 条，操作人 {}({})", requests.size(), user.name(), user.role());
        return result;
    }

    // ---------------- 导出 ----------------

    /** 按当前筛选条件导出档案明细（数据范围与列表一致） */
    public byte[] exportPatients(PatientQuery query) {
        LoginUser user = UserContext.require();
        List<List<?>> rows = new ArrayList<>();
        rows.add(EXPORT_HEADERS);

        List<PatientVO> list = patientService.applyScope(query)
                ? patientMapper.selectForExport(query, EXPORT_LIMIT)
                : List.of();

        LocalDate today = LocalDate.now();
        for (PatientVO vo : list) {
            Integer age = vo.getBirthday() == null ? null
                    : Period.between(vo.getBirthday(), today).getYears();
            rows.add(Arrays.asList(
                    vo.getPatientNo(), vo.getName(), vo.getGender(), age,
                    vo.getBirthday() == null ? "" : vo.getBirthday().format(DATE_FMT),
                    vo.getAddress(), vo.getDoctorName(), vo.getDoctorTeam(),
                    vo.getRiskLevel(),
                    Integer.valueOf(1).equals(vo.getSignFlag()) ? "是" : "否",
                    vo.getStatus(), vo.getDiseaseNames(),
                    vo.getCreatedAt() == null ? "" : vo.getCreatedAt().withNano(0).toString()));
        }
        List<String> tips = new ArrayList<>();
        if (list.size() >= EXPORT_LIMIT) {
            tips.add("# 已达到单次导出上限 " + EXPORT_LIMIT + " 行，请加筛选条件缩小范围后分批导出");
        }
        return withWatermark(user.name(), list.size(), rows, tips);
    }

    /** 档案统计报表：团队 × 风险分层人数（数据范围与列表一致） */
    public byte[] exportSummary() {
        LoginUser user = UserContext.require();
        DataScope scope = DataScopes.of(user);
        String teamName = null;
        boolean nothing = false;
        if (scope == DataScope.TEAM) {
            if (DataScopes.teamScopeAvailable(user)) {
                teamName = user.team();
            } else {
                nothing = true;
            }
        } else if (scope != DataScope.ALL) {
            nothing = true;
        }

        List<TeamRiskSummaryVO> list = nothing ? List.of() : patientMapper.selectTeamRiskSummary(teamName);
        List<List<?>> rows = new ArrayList<>();
        rows.add(List.of("团队", "风险分层", "在管人数"));
        long total = 0;
        for (TeamRiskSummaryVO vo : list) {
            rows.add(Arrays.asList(vo.getTeamName(), vo.getRiskLevel(), vo.getTotal()));
            total += vo.getTotal();
        }
        rows.add(Arrays.asList("合计", "", total));
        return withWatermark(user.name(), list.size(), rows, List.of());
    }

    // ---------------- 小工具 ----------------

    /** 首行加水印（含真实条数），其后可选若干提示行，再正文 */
    private byte[] withWatermark(String user, int count, List<List<?>> rows, List<String> tips) {
        List<List<?>> all = new ArrayList<>();
        all.add(List.of("# 本文件为内部数据，禁止外传；导出人：" + user
                + "，导出时间：" + LocalDateTime.now().withNano(0)
                + "，共 " + count + " 行"));
        for (String tip : tips) {
            all.add(List.of(tip));
        }
        all.addAll(rows);
        return CsvUtils.toBytes(all);
    }

    private String cell(List<String> row, int index) {
        return index < row.size() && row.get(index) != null ? row.get(index) : "";
    }

    /** 病种编码支持 | 、 , ； 与空格混着写 */
    private List<String> splitCodes(String raw) {
        List<String> codes = new ArrayList<>();
        if (raw == null || raw.isBlank()) {
            return codes;
        }
        for (String part : raw.split("[|、,，;；\\s]+")) {
            String code = part.trim().toUpperCase();
            if (!code.isEmpty()) {
                codes.add(code);
            }
        }
        return codes;
    }

    private LocalDate parseDate(String text) {
        String t = text.replace('/', '-').replace('.', '-').trim();
        try {
            return LocalDate.parse(t, DATE_FMT);
        } catch (RuntimeException ex) {
            return null;
        }
    }

    private Integer parseSign(String text) {
        if (text.isEmpty() || "是".equals(text) || "1".equals(text)
                || "Y".equalsIgnoreCase(text) || "true".equalsIgnoreCase(text)) {
            return 1;
        }
        if ("否".equals(text) || "0".equals(text) || "N".equalsIgnoreCase(text)
                || "false".equalsIgnoreCase(text)) {
            return 0;
        }
        return null;
    }
}
