package com.med.module.reminder.service;

import com.med.common.BizException;
import com.med.common.PageResult;
import com.med.common.ResultCode;
import com.med.module.reminder.dto.ReminderConfirmRequest;
import com.med.module.reminder.dto.ReminderCreateRequest;
import com.med.module.reminder.dto.ReminderUpdateRequest;
import com.med.module.reminder.entity.MedicationReminder;
import com.med.module.reminder.entity.MedicationReminderRecord;
import com.med.module.reminder.mapper.MedicationReminderMapper;
import com.med.module.reminder.vo.MedicationReminderVO;
import com.med.module.reminder.vo.FollowupVO;
import com.med.module.reminder.vo.ReminderRecordVO;
import com.med.module.reminder.vo.ReminderSummaryVO;
import com.med.security.PatientScopeGuard;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

/**
 * 用药提醒业务（F5-02）：护士按患者作息设置提醒时间/方式/接收人，
 * 模拟发送生成当日记录，患者或家属确认后记录反馈时间。
 */
@Service
public class MedicationReminderService {

    private static final Set<String> REMIND_TYPES = Set.of("短信+微信", "仅短信", "电话外呼");
    private static final Set<String> RECEIVERS = Set.of("患者本人", "授权家属");
    private static final Set<String> STATUSES = Set.of("启用", "停用");

    private final MedicationReminderMapper reminderMapper;
    private final PatientScopeGuard scopeGuard;

    public MedicationReminderService(MedicationReminderMapper reminderMapper,
                                     PatientScopeGuard scopeGuard) {
        this.reminderMapper = reminderMapper;
        this.scopeGuard = scopeGuard;
    }

    public MedicationReminderVO create(ReminderCreateRequest req) {
        validateRemindType(req.getRemindType());
        validateReceiver(req.getReceiver(), req.getReceiverName());
        scopeGuard.assertAccessible(reminderMapper.findPatientIdByMedication(req.getMedicationId()));
        if (reminderMapper.countMedicationOfActivePatient(req.getMedicationId()) == 0) {
            throw new BizException(ResultCode.NOT_FOUND.code(), "用药方案不存在或患者已不在管，无法设置提醒");
        }
        if (reminderMapper.countDuplicate(req.getMedicationId(), req.getRemindTime()) > 0) {
            throw new BizException(ResultCode.PARAM_ERROR.code(), "该用药方案在所选时间点已有提醒设置");
        }

        MedicationReminder reminder = new MedicationReminder();
        reminder.setMedicationId(req.getMedicationId());
        reminder.setRemindTime(req.getRemindTime());
        reminder.setRemindType(req.getRemindType());
        reminder.setReceiver(req.getReceiver());
        reminder.setReceiverName(req.getReceiverName());
        reminder.setReceiverPhone(req.getReceiverPhone());
        reminder.setStatus("启用");
        reminderMapper.insert(reminder);
        return reminderMapper.findById(reminder.getId());
    }

    public MedicationReminderVO update(Long id, ReminderUpdateRequest req) {
        MedicationReminderVO existing = reminderMapper.findById(id);
        if (existing == null) {
            throw new BizException(ResultCode.NOT_FOUND.code(), "提醒设置不存在");
        }
        scopeGuard.assertAccessible(existing.getPatientId());
        if (req.getRemindType() != null) {
            validateRemindType(req.getRemindType());
        }
        if (req.getReceiver() != null) {
            validateReceiver(req.getReceiver(), req.getReceiverName());
        }
        if (req.getStatus() != null && !STATUSES.contains(req.getStatus())) {
            throw new BizException(ResultCode.PARAM_ERROR.code(), "状态仅支持：启用/停用");
        }
        if (req.getRemindTime() != null
                && !req.getRemindTime().equals(existing.getRemindTime())
                && reminderMapper.countDuplicate(existing.getMedicationId(), req.getRemindTime()) > 0) {
            throw new BizException(ResultCode.PARAM_ERROR.code(), "该用药方案在所选时间点已有提醒设置");
        }
        reminderMapper.update(id, req);
        return reminderMapper.findById(id);
    }

    public PageResult<MedicationReminderVO> page(Long patientId, String keyword, String status,
                                                 int page, int size) {
        if (StringUtils.hasText(status) && !STATUSES.contains(status)) {
            throw new BizException(ResultCode.PARAM_ERROR.code(), "状态筛选值不合法");
        }
        int safeSize = Math.min(Math.max(size, 1), 100);
        int safePage = Math.max(page, 1);
        if (patientId != null) {
            scopeGuard.assertAccessible(patientId);
        }
        String team = scopeGuard.teamFilter();
        List<MedicationReminderVO> list = reminderMapper.selectPage(
                patientId, keyword, status, team, (safePage - 1) * safeSize, safeSize);
        long total = reminderMapper.countPage(patientId, keyword, status, team);
        return PageResult.of(total, safePage, safeSize, list);
    }

    /** 模拟发送：为当日生成一条未确认记录（重复发送幂等返回已有记录） */
    public ReminderRecordVO send(Long id) {
        MedicationReminderVO reminder = reminderMapper.findById(id);
        if (reminder != null) {
            scopeGuard.assertAccessible(reminder.getPatientId());
        }
        if (reminder == null) {
            throw new BizException(ResultCode.NOT_FOUND.code(), "提醒设置不存在");
        }
        if (!"启用".equals(reminder.getStatus())) {
            throw new BizException(ResultCode.BIZ_ERROR.code(), "提醒设置已停用，请先启用再发送");
        }
        LocalDate today = LocalDate.now();
        Long recordId = reminderMapper.findRecordIdOfDay(id, today);
        if (recordId == null) {
            MedicationReminderRecord record = new MedicationReminderRecord();
            record.setReminderId(id);
            record.setPatientId(reminder.getPatientId());
            record.setRemindDate(today);
            record.setRemindTime(reminder.getRemindTime());
            reminderMapper.insertRecord(record);
            recordId = record.getId();
        }
        return reminderMapper.findRecordById(recordId);
    }

    /** 患者/家属确认收到提醒：记录反馈时间与确认人 */
    public ReminderRecordVO confirm(Long recordId, ReminderConfirmRequest req) {
        if (!RECEIVERS.contains(req.getConfirmBy())) {
            throw new BizException(ResultCode.PARAM_ERROR.code(), "确认人仅支持：患者本人/授权家属");
        }
        ReminderRecordVO record = reminderMapper.findRecordById(recordId);
        if (record == null) {
            throw new BizException(ResultCode.NOT_FOUND.code(), "提醒记录不存在");
        }
        if ("已确认".equals(record.getConfirmStatus())) {
            throw new BizException(ResultCode.PARAM_ERROR.code(), "该提醒已确认，请勿重复确认");
        }
        reminderMapper.confirmRecord(recordId, LocalDateTime.now(), req.getConfirmBy());
        return reminderMapper.findRecordById(recordId);
    }

    public PageResult<ReminderRecordVO> recordPage(Long patientId, String keyword, String confirmStatus,
                                                   LocalDate startDate, LocalDate endDate,
                                                   int page, int size) {
        if (StringUtils.hasText(confirmStatus) && !Set.of("未确认", "已确认").contains(confirmStatus)) {
            throw new BizException(ResultCode.PARAM_ERROR.code(), "确认状态筛选值不合法");
        }
        if (startDate != null && endDate != null && endDate.isBefore(startDate)) {
            throw new BizException(ResultCode.PARAM_ERROR.code(), "结束日期不能早于开始日期");
        }
        int safeSize = Math.min(Math.max(size, 1), 100);
        int safePage = Math.max(page, 1);
        if (patientId != null) {
            scopeGuard.assertAccessible(patientId);
        }
        String team = scopeGuard.teamFilter();
        List<ReminderRecordVO> list = reminderMapper.selectRecordPage(
                patientId, keyword, confirmStatus, startDate, endDate, team,
                (safePage - 1) * safeSize, safeSize);
        long total = reminderMapper.countRecordPage(patientId, keyword, confirmStatus, startDate, endDate, team);
        return PageResult.of(total, safePage, safeSize, list);
    }

    public ReminderSummaryVO summary() {
        ReminderSummaryVO vo = new ReminderSummaryVO();
        String team = scopeGuard.teamFilter();
        long todayTotal = reminderMapper.countTodayTotal(team);
        long todayConfirmed = reminderMapper.countTodayConfirmed(team);
        vo.setTodayTotal(todayTotal);
        vo.setTodayConfirmed(todayConfirmed);
        vo.setTodayUnconfirmed(todayTotal - todayConfirmed);
        long total30d = reminderMapper.countLast30dTotal(team);
        long confirmed30d = reminderMapper.countLast30dConfirmed(team);
        vo.setConfirmRate30d(total30d == 0 ? 0 : (int) Math.round(confirmed30d * 100.0 / total30d));
        return vo;
    }

    /** 漏服跟进名单（F5-05）：最近 3 次提醒全部未确认的在管患者，生成护士待办 */
    public List<FollowupVO> followupList() {
        return reminderMapper.selectFollowupList(scopeGuard.teamFilter());
    }

    private void validateRemindType(String remindType) {
        if (!REMIND_TYPES.contains(remindType)) {
            throw new BizException(ResultCode.PARAM_ERROR.code(), "提醒方式仅支持：短信+微信/仅短信/电话外呼");
        }
    }

    private void validateReceiver(String receiver, String receiverName) {
        if (!RECEIVERS.contains(receiver)) {
            throw new BizException(ResultCode.PARAM_ERROR.code(), "接收人仅支持：患者本人/授权家属");
        }
        if ("授权家属".equals(receiver) && !StringUtils.hasText(receiverName)) {
            throw new BizException(ResultCode.PARAM_ERROR.code(), "接收人为授权家属时必须填写家属姓名");
        }
    }
}
