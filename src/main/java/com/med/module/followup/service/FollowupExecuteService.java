package com.med.module.followup.service;

import com.med.common.BizException;
import com.med.common.ResultCode;
import com.med.module.followup.dto.TaskCompleteRequest;
import com.med.module.followup.mapper.FollowupTaskMapper;
import com.med.module.followup.vo.AttachmentVO;
import com.med.module.followup.vo.LastRecordVO;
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
}
