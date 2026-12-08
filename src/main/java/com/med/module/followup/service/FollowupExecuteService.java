package com.med.module.followup.service;

import com.med.common.BizException;
import com.med.common.ResultCode;
import com.med.module.followup.dto.TaskCompleteRequest;
import com.med.module.followup.mapper.FollowupTaskMapper;
import com.med.module.followup.vo.AttachmentVO;
import com.med.module.followup.vo.LastRecordVO;
import com.med.module.followup.vo.ScriptVO;
import com.med.module.followup.vo.SummaryDraftVO;
import com.med.module.followup.vo.TaskExecuteVO;
import com.med.module.followup.vo.TaskVO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * 随访执行（F4-02 电话随访 / F4-03 门诊与上门随访）：
 * 执行详情（上次随访结论 + 本次核实项）、提交随访记录并完成任务、随访附件上传与下载。
 */
@Service
public class FollowupExecuteService {

    private static final Set<String> WAYS = Set.of("电话随访", "门诊随访", "上门随访");
    private static final Set<String> COMPLIANCES = Set.of("规律", "间断", "不服药");
    private static final long MAX_ATTACHMENT_BYTES = 5L * 1024 * 1024;

    private final FollowupTaskMapper taskMapper;

    @Value("${app.upload.dir:./uploads}")
    private String uploadDir;

    public FollowupExecuteService(FollowupTaskMapper taskMapper) {
        this.taskMapper = taskMapper;
    }

    /** 执行详情：任务 + 上次随访结论 + 本次需核实项 + 附件 */
    public TaskExecuteVO detail(Long taskId) {
        TaskVO task = requireTask(taskId);
        TaskExecuteVO vo = new TaskExecuteVO();
        vo.setTask(task);
        LastRecordVO last = taskMapper.findLastRecordByPatient(task.getPatientId());
        vo.setLastFollowup(last);
        vo.setChecklist(checklistOf(task.getDiseaseName()));
        vo.setAttachments(taskMapper.selectAttachments(taskId));
        vo.setGeneratedAt(LocalDateTime.now());
        return vo;
    }

    /** 提交随访记录并完成任务（必填校验 TC-F4-03；重复提交防护 TC-F4-08） */
    @Transactional
    public TaskVO complete(Long taskId, TaskCompleteRequest req) {
        TaskVO task = requireTask(taskId);
        if (!WAYS.contains(req.getFollowupWay())) {
            throw new BizException(ResultCode.PARAM_ERROR.code(), "随访方式仅支持：电话随访/门诊随访/上门随访");
        }
        if (!COMPLIANCES.contains(req.getCompliance())) {
            throw new BizException(ResultCode.PARAM_ERROR.code(), "服药依从性仅支持：规律/间断/不服药");
        }
        if (!"待执行".equals(task.getStatus())) {
            throw new BizException(ResultCode.BIZ_ERROR.code(), "该任务已完成，请勿重复提交");
        }
        LocalDate today = LocalDate.now();
        taskMapper.insertRecord(taskId, today, req.getFollowupWay(), req.getContent(),
                req.getMetricSummary(), req.getMedicationDesc(), req.getCompliance(), req.getNextAdvice());
        taskMapper.completeTask(taskId, today);
        return taskMapper.findTaskById(taskId);
    }

    /** 上传随访附件（≤5MB，TC-F4-07） */
    public AttachmentVO upload(Long taskId, MultipartFile file) {
        TaskVO task = requireTask(taskId);
        if (file == null || file.isEmpty()) {
            throw new BizException(ResultCode.PARAM_ERROR.code(), "请选择要上传的附件");
        }
        if (file.getSize() > MAX_ATTACHMENT_BYTES) {
            throw new BizException(ResultCode.PARAM_ERROR.code(), "附件不能超过 5MB");
        }
        String rawName = StringUtils.cleanPath(file.getOriginalFilename() == null ? "attachment" : file.getOriginalFilename());
        String fileName = new java.io.File(rawName).getName();
        String stored = UUID.randomUUID().toString().replace("-", "") + "_" + fileName;
        try {
            Path dir = Paths.get(uploadDir, String.valueOf(taskId));
            Files.createDirectories(dir);
            Path target = dir.resolve(stored);
            try (var in = file.getInputStream()) {
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            }
            taskMapper.insertAttachment(taskId, task.getPatientId(), fileName,
                    dir.resolve(stored).toString(), file.getSize());
        } catch (IOException e) {
            throw new BizException(ResultCode.SYSTEM_ERROR.code(), "附件保存失败，请稍后重试");
        }
        List<AttachmentVO> list = taskMapper.selectAttachments(taskId);
        return list.isEmpty() ? null : list.get(0);
    }

    public List<AttachmentVO> attachments(Long taskId) {
        requireTask(taskId);
        return taskMapper.selectAttachments(taskId);
    }

    /** 附件元信息（含存在性校验） */
    public AttachmentVO attachmentsOf(Long attachmentId) {
        AttachmentVO att = taskMapper.findAttachment(attachmentId);
        if (att == null) {
            throw new BizException(ResultCode.NOT_FOUND.code(), "附件不存在");
        }
        return att;
    }

    /** 附件下载（服务器存储路径不外泄，按附件 id 定位） */
    public Resource download(Long attachmentId) {
        attachmentsOf(attachmentId);
        String path = taskMapper.findAttachmentPath(attachmentId);
        if (!StringUtils.hasText(path)) {
            throw new BizException(ResultCode.NOT_FOUND.code(), "附件不存在");
        }
        Path filePath = Paths.get(path);
        if (!Files.exists(filePath)) {
            throw new BizException(ResultCode.NOT_FOUND.code(), "附件文件已丢失，请联系管理员");
        }
        return new FileSystemResource(filePath);
    }

    private TaskVO requireTask(Long taskId) {
        TaskVO task = taskMapper.findTaskById(taskId);
        if (task == null) {
            throw new BizException(ResultCode.NOT_FOUND.code(), "随访任务不存在");
        }
        return task;
    }

    /** 本次需核实项：按病种给出（F4-04 话术提纲的基础） */
    private List<String> checklistOf(String diseaseName) {
        if (diseaseName != null && diseaseName.contains("糖尿病")) {
            return List.of("本次血糖与用药情况", "是否漏服降糖药", "饮食与运动执行", "有无头晕、乏力等低血糖症状");
        }
        if (diseaseName != null && diseaseName.contains("高血压")) {
            return List.of("本次血压测量值", "是否按时服药、有无漏服", "有无头晕、头痛等症状");
        }
        return List.of("本次关键指标", "用药与漏服情况", "症状变化");
    }

    /** 话术提纲（F4-04，TC-F4-04）：规则引擎生成，含上次结论回顾与本次核实项，可编辑 */
    public ScriptVO script(Long taskId) {
        TaskVO task = requireTask(taskId);
        LastRecordVO last = taskMapper.findLastRecordByPatient(task.getPatientId());
        StringBuilder sb = new StringBuilder();
        sb.append("【随访话术提纲】").append(task.getPatientName()).append("（").append(task.getRiskLevel()).append("）\n\n");
        sb.append("一、开场\n")
          .append("您好，我是").append(task.getExecutorName() == null ? "签约团队" : task.getExecutorName())
          .append("，您的家庭医生团队随访人员。现在方便花两分钟做个随访吗？\n\n");
        sb.append("二、上次随访结论回顾\n");
        if (last != null) {
            sb.append(last.getFollowupDate()).append(" ").append(last.getFollowupWay())
              .append("，服药依从性为「").append(last.getCompliance()).append("」。")
              .append(StringUtils.hasText(last.getMetricSummary()) ? "当时指标：" + last.getMetricSummary() + "。" : "")
              .append("\n");
        } else {
            sb.append("本次为首次随访，先了解您最近的健康情况和用药安排。\n");
        }
        sb.append("\n三、本次需核实\n");
        List<String> checklist = checklistOf(task.getDiseaseName());
        for (int i = 0; i < checklist.size(); i++) {
            sb.append(i + 1).append(". ").append(checklist.get(i)).append("\n");
        }
        sb.append("\n四、结束语\n")
          .append("感谢您的配合。请按医嘱规律服药，如有不舒服随时联系我们的团队。\n");
        sb.append("（话术提纲由智能生成，可自行编辑调整）");

        ScriptVO vo = new ScriptVO();
        vo.setTaskId(taskId);
        vo.setScriptText(sb.toString());
        vo.setGeneratedAt(LocalDateTime.now());
        return vo;
    }

    /** 摘要草稿（F4-04，TC-F4-05）：基于已填表单生成，仅返回文本不入档 */
    public SummaryDraftVO draftSummary(Long taskId, TaskCompleteRequest req) {
        TaskVO task = requireTask(taskId);
        String way = StringUtils.hasText(req.getFollowupWay()) ? req.getFollowupWay() : "随访";
        String compliance = StringUtils.hasText(req.getCompliance()) ? req.getCompliance() : "未评估";
        StringBuilder sb = new StringBuilder();
        sb.append(LocalDate.now()).append(" ").append(way).append("随访：患者").append(task.getPatientName())
          .append("（").append(task.getRiskLevel()).append("），本次服药依从性为「").append(compliance).append("」。\n");
        if (StringUtils.hasText(req.getContent())) {
            sb.append("随访要点：").append(req.getContent().trim()).append("\n");
        }
        sb.append("本次指标：").append(StringUtils.hasText(req.getMetricSummary()) ? req.getMetricSummary() : "—")
          .append("；用药情况：").append(StringUtils.hasText(req.getMedicationDesc()) ? req.getMedicationDesc() : "—")
          .append("。\n");
        if (StringUtils.hasText(req.getNextAdvice())) {
            sb.append("下次建议：").append(req.getNextAdvice().trim()).append("\n");
        }
        sb.append("（本摘要由智能生成 · 仅供参考，经护士确认采纳后随随访记录入档）");

        SummaryDraftVO vo = new SummaryDraftVO();
        vo.setTaskId(taskId);
        vo.setDraftText(sb.toString());
        vo.setGeneratedAt(LocalDateTime.now());
        return vo;
    }
}
