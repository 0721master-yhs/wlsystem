package com.med.module.system.service;

import com.med.common.BizException;
import com.med.common.CsvUtils;
import com.med.common.PageResult;
import com.med.common.ResultCode;
import com.med.common.SqlLike;
import com.med.module.system.dto.AccessLogQuery;
import com.med.module.system.dto.AuditQuery;
import com.med.module.system.entity.SysAuditLog;
import com.med.module.system.mapper.SysAuditLogMapper;
import com.med.module.system.vo.AuditAccessLogVO;
import com.med.module.system.vo.AuditLogVO;
import com.med.security.LoginUser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 审计服务（F1-06）。
 *
 * <p>两个职责：<b>写</b>（拦截器把操作落库）与<b>查/导出</b>（管理员按人、时间、操作类型倒查）。</p>
 *
 * <p>写日志绝不能影响业务：{@link #record} 内部吞掉所有异常，只打 warn。
 * 否则一次日志表写失败会让"建档成功"变成"建档 500"。</p>
 */
@Service
public class AuditService {

    private static final Logger log = LoggerFactory.getLogger(AuditService.class);

    /** 导出行数上限：审计导出是核查用，不是备份用，一次拉几万行会拖垮页面。 */
    private static final int EXPORT_LIMIT = 5000;

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final SysAuditLogMapper auditLogMapper;

    public AuditService(SysAuditLogMapper auditLogMapper) {
        this.auditLogMapper = auditLogMapper;
    }

    // ---------------- 写 ----------------

    public void record(SysAuditLog entry) {
        try {
            auditLogMapper.insert(entry);
        } catch (Exception e) {
            log.warn("写审计日志失败（不影响业务）：{} {} {}", entry.getModule(), entry.getAction(), e.getMessage());
        }
    }

    // ---------------- 查 ----------------

    public PageResult<AuditLogVO> page(AuditQuery q) {
        LocalDateTime from = parseFrom(q.getFrom());
        LocalDateTime toExclusive = parseToExclusive(q.getTo());
        escapeAuditQuery(q);
        long total = auditLogMapper.countLogs(q, from, toExclusive);
        if (total == 0) {
            return PageResult.of(0, q.pageSafe(), q.sizeSafe(), List.of());
        }
        List<AuditLogVO> list = auditLogMapper.selectLogs(q, from, toExclusive, q.offset(), q.sizeSafe());
        return PageResult.of(total, q.pageSafe(), q.sizeSafe(), list);
    }

    public PageResult<AuditAccessLogVO> accessPage(AccessLogQuery q) {
        LocalDateTime from = parseFrom(q.getFrom());
        LocalDateTime toExclusive = parseToExclusive(q.getTo());
        escapeAccessQuery(q);
        long total = auditLogMapper.countAccessLogs(q, from, toExclusive);
        if (total == 0) {
            return PageResult.of(0, q.pageSafe(), q.sizeSafe(), List.of());
        }
        List<AuditAccessLogVO> list = auditLogMapper.selectAccessLogs(q, from, toExclusive, q.offset(), q.sizeSafe());
        return PageResult.of(total, q.pageSafe(), q.sizeSafe(), list);
    }

    // ---------------- 导出 ----------------

    public String exportCsv(AuditQuery q, LoginUser operator) {
        escapeAuditQuery(q);
        List<AuditLogVO> rows = auditLogMapper.selectLogs(q, parseFrom(q.getFrom()), parseToExclusive(q.getTo()),
                0, EXPORT_LIMIT);
        StringBuilder sb = new StringBuilder(rows.size() * 96);
        appendWatermark(sb, operator, rows.size());
        sb.append("发生时间,操作人,账号,角色,团队,模块,操作,对象类型,对象ID,方法,请求路径,结果,耗时(ms),来源IP,失败原因\r\n");
        for (AuditLogVO r : rows) {
            sb.append(csv(r.getCreatedAt() == null ? "" : r.getCreatedAt().toString())).append(',')
                    .append(csv(r.getRealName())).append(',')
                    .append(csv(r.getUsername())).append(',')
                    .append(csv(r.getRoleCode())).append(',')
                    .append(csv(r.getTeamName())).append(',')
                    .append(csv(r.getModule())).append(',')
                    .append(csv(r.getAction())).append(',')
                    .append(csv(r.getBizType())).append(',')
                    .append(csv(r.getBizId())).append(',')
                    .append(csv(r.getMethod())).append(',')
                    .append(csv(r.getUri())).append(',')
                    .append(Boolean.TRUE.equals(r.getSuccess()) ? "成功" : "失败").append(',')
                    .append(r.getCostMs() == null ? "" : r.getCostMs()).append(',')
                    .append(csv(r.getIp())).append(',')
                    .append(csv(r.getErrorMsg())).append("\r\n");
        }
        return sb.toString();
    }

    public String exportAccessCsv(AccessLogQuery q, LoginUser operator) {
        escapeAccessQuery(q);
        List<AuditAccessLogVO> rows = auditLogMapper.selectAccessLogs(q, parseFrom(q.getFrom()),
                parseToExclusive(q.getTo()), 0, EXPORT_LIMIT);
        StringBuilder sb = new StringBuilder(rows.size() * 80);
        appendWatermark(sb, operator, rows.size());
        sb.append("调阅时间,患者ID,患者姓名,调阅人,角色,团队,调阅类型,用途\r\n");
        for (AuditAccessLogVO r : rows) {
            sb.append(csv(r.getCreatedAt() == null ? "" : r.getCreatedAt().toString())).append(',')
                    .append(r.getPatientId() == null ? "" : r.getPatientId()).append(',')
                    .append(csv(r.getPatientName())).append(',')
                    .append(csv(r.getUserName())).append(',')
                    .append(csv(r.getRoleCode())).append(',')
                    .append(csv(r.getTeamName())).append(',')
                    .append(csv(r.getAccessType())).append(',')
                    .append(csv(r.getPurpose())).append("\r\n");
        }
        return sb.toString();
    }

    /**
     * 首行水印：导出的文件一旦外传，能追到是谁导的、什么时候导的。
     * 需求规约的"导出审批加水印"在实训版本里先落成这一行，审批流不在本期范围。
     */
    private void appendWatermark(StringBuilder sb, LoginUser operator, int count) {
        String who = operator == null ? "未知" : operator.name();
        sb.append("# 本文件为内部数据，禁止外传；导出人：").append(who)
                .append("，导出时间：").append(LocalDateTime.now().withNano(0))
                .append("，共 ").append(count).append(" 行\r\n");
    }

    private String csv(String value) {
        // 统一复用 CsvUtils.escape：引号/逗号/换行转义，且对 = + - @ 开头的值加单引号防公式注入
        return CsvUtils.escape(value);
    }

    /** 审计查询里按人模糊搜的字段先转义 LIKE 通配符（SQL 里是 ESCAPE '!'）。 */
    private void escapeAuditQuery(AuditQuery q) {
        if (q.getUsername() != null) {
            q.setUsername(SqlLike.escape(q.getUsername().trim()));
        }
        if (q.getRealName() != null) {
            q.setRealName(SqlLike.escape(q.getRealName().trim()));
        }
    }

    private void escapeAccessQuery(AccessLogQuery q) {
        if (q.getUserName() != null) {
            q.setUserName(SqlLike.escape(q.getUserName().trim()));
        }
    }

    private LocalDateTime parseFrom(String date) {
        if (date == null || date.isBlank()) {
            return null;
        }
        return parseDate(date).atStartOfDay();
    }

    private LocalDateTime parseToExclusive(String date) {
        if (date == null || date.isBlank()) {
            return null;
        }
        return parseDate(date).plusDays(1).atStartOfDay();
    }

    private LocalDate parseDate(String date) {
        try {
            return LocalDate.parse(date.trim(), DATE);
        } catch (java.time.format.DateTimeParseException ex) {
            throw new BizException(ResultCode.PARAM_ERROR.code(),
                    "日期格式应为 yyyy-MM-dd，当前是「" + date.trim() + "」");
        }
    }
}
