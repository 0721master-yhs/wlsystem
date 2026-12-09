-- ---------------------------------------------------------------
-- 慢病管理与随访平台 · 初始化脚本
-- 说明：
--   1) 本脚本由 docker-compose 首次启动 MySQL 时自动执行；
--   2) 表结构对应《数据存储设计说明书》的 10 张业务表；
--   3) sys_user 为登录所需的系统用户表（业务表之外的最小补充）；
--   4) 外键关系在应用层校验，此处只建索引，不建物理外键。
-- ---------------------------------------------------------------

CREATE TABLE IF NOT EXISTS doctor (
  id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '医生ID',
  doctor_no     VARCHAR(20)  NOT NULL COMMENT '机构内唯一工号',
  name          VARCHAR(32)  NOT NULL COMMENT '姓名',
  title         VARCHAR(20)  NOT NULL COMMENT '职称',
  team_name     VARCHAR(32)  NOT NULL COMMENT '所属家庭医生团队',
  phone         VARCHAR(20)  DEFAULT NULL COMMENT '工作联系电话',
  max_patients  INT          DEFAULT NULL COMMENT '可管理的在管患者数量',
  status        VARCHAR(10)  NOT NULL DEFAULT '在岗' COMMENT '在岗/离岗',
  created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_doctor_no (doctor_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='家庭医生表';

CREATE TABLE IF NOT EXISTS disease (
  id             BIGINT       NOT NULL AUTO_INCREMENT COMMENT '病种ID',
  disease_code   VARCHAR(20)  NOT NULL COMMENT '病种编码',
  disease_name   VARCHAR(32)  NOT NULL COMMENT '病种名称',
  manage_type    VARCHAR(20)  NOT NULL COMMENT '管理类型',
  followup_freq  VARCHAR(20)  DEFAULT NULL COMMENT '推荐年度随访次数',
  level_rule     TEXT         DEFAULT NULL COMMENT '分层依据与判定说明',
  status         VARCHAR(10)  NOT NULL DEFAULT '启用',
  created_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_disease_code (disease_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='慢病病种表';

CREATE TABLE IF NOT EXISTS patient (
  id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '患者ID',
  patient_no  VARCHAR(20)  NOT NULL COMMENT '辖区唯一编号',
  name        VARCHAR(32)  NOT NULL COMMENT '姓名',
  gender      VARCHAR(4)   DEFAULT NULL COMMENT '男/女',
  birthday    DATE         DEFAULT NULL,
  address     VARCHAR(128) NOT NULL COMMENT '所属社区与门牌号',
  doctor_id   BIGINT       NOT NULL COMMENT '签约家庭医生',
  risk_level  VARCHAR(10)  NOT NULL COMMENT '低危/中危/高危/极高危',
  sign_flag   TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '是否签约',
  status      VARCHAR(10)  NOT NULL DEFAULT '在管' COMMENT '在管/失访/转出/死亡',
  created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_patient_no (patient_no),
  KEY idx_patient_doctor (doctor_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='患者信息表';

CREATE TABLE IF NOT EXISTS patient_disease (
  id             BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  patient_id     BIGINT       NOT NULL COMMENT '患者ID',
  disease_id     BIGINT       NOT NULL COMMENT '病种ID（disease.id）',
  confirmed_at   DATE         DEFAULT NULL COMMENT '确诊日期',
  complication   VARCHAR(128) DEFAULT NULL COMMENT '并发症说明',
  created_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_patient_disease (patient_id, disease_id),
  KEY idx_pd_disease (disease_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='患者病种关联表（多病种并存，F1-02）';

CREATE TABLE IF NOT EXISTS health_metric (
  id             BIGINT       NOT NULL AUTO_INCREMENT,
  patient_id     BIGINT       NOT NULL,
  disease_id     BIGINT       NOT NULL,
  metric_type    VARCHAR(20)  NOT NULL COMMENT '血压/空腹血糖/餐后血糖/糖化血红蛋白/体重/体重指数/心率',
  metric_value   DECIMAL(6,2) NOT NULL COMMENT '测量数值（血压为收缩压）',
  metric_value2  DECIMAL(6,2) DEFAULT NULL COMMENT '舒张压（仅血压使用）',
  unit           VARCHAR(10)  NOT NULL COMMENT 'mmHg / mmol/L / kg',
  measure_date   DATE         NOT NULL,
  measure_way    VARCHAR(20)  NOT NULL COMMENT '随访测量/门诊测量/自报',
  abnormal_flag  TINYINT(1)   NOT NULL DEFAULT 0,
  recorder_id    BIGINT       DEFAULT NULL COMMENT '录入人（sys_user.id）',
  alert_id       BIGINT       DEFAULT NULL COMMENT '关联预警（alert.id）',
  created_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_metric_patient_date (patient_id, measure_date),
  KEY idx_metric_type (metric_type),
  KEY idx_metric_abnormal (patient_id, metric_type, abnormal_flag, measure_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='指标记录表';

CREATE TABLE IF NOT EXISTS followup_plan (
  id             BIGINT      NOT NULL AUTO_INCREMENT,
  patient_id     BIGINT      NOT NULL,
  disease_id     BIGINT      NOT NULL,
  plan_year      VARCHAR(10) NOT NULL,
  followup_freq  VARCHAR(20) NOT NULL,
  followup_way   VARCHAR(20) NOT NULL,
  next_date      DATE        DEFAULT NULL,
  doctor_id      BIGINT      NOT NULL,
  status         VARCHAR(10) NOT NULL DEFAULT '执行中',
  created_at     DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_plan_patient_disease_year (patient_id, disease_id, plan_year),
  KEY idx_plan_patient_year (patient_id, plan_year)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='随访计划表';

CREATE TABLE IF NOT EXISTS followup_task (
  id           BIGINT      NOT NULL AUTO_INCREMENT,
  plan_id      BIGINT      NOT NULL,
  task_type    VARCHAR(20) NOT NULL COMMENT '首次随访/常规随访/专项随访',
  plan_date    DATE        NOT NULL,
  executor_id  BIGINT      NOT NULL COMMENT '执行人（医生或护士）',
  risk_level   VARCHAR(10) NOT NULL,
  finish_date  DATE        DEFAULT NULL,
  status       VARCHAR(10) NOT NULL DEFAULT '待执行',
  created_at   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_task_exec_status (executor_id, status, plan_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='随访任务表';

CREATE TABLE IF NOT EXISTS followup_record (
  id               BIGINT       NOT NULL AUTO_INCREMENT,
  task_id          BIGINT       NOT NULL,
  followup_date    DATE         NOT NULL,
  followup_way     VARCHAR(20)  NOT NULL,
  content          TEXT         DEFAULT NULL,
  metric_summary   VARCHAR(128) DEFAULT NULL,
  medication_desc  VARCHAR(128) DEFAULT NULL,
  compliance       VARCHAR(10)  NOT NULL,
  next_advice      TEXT         DEFAULT NULL,
  created_at       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_record_task (task_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='随访记录表';

CREATE TABLE IF NOT EXISTS medication (
  id               BIGINT      NOT NULL AUTO_INCREMENT,
  patient_id       BIGINT      NOT NULL,
  drug_name        VARCHAR(64) NOT NULL,
  dosage           VARCHAR(32) NOT NULL,
  freq             VARCHAR(32) NOT NULL,
  start_date       DATE        NOT NULL,
  end_date         DATE        DEFAULT NULL,
  adherence_level  VARCHAR(10) DEFAULT NULL COMMENT '规律/间断/不服药',
  created_at       DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_med_patient (patient_id, start_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用药记录表';

CREATE TABLE IF NOT EXISTS alert (
  id              BIGINT      NOT NULL AUTO_INCREMENT,
  patient_id      BIGINT      NOT NULL,
  alert_type      VARCHAR(20) NOT NULL COMMENT '指标异常/失访/漏服药/连续未测量',
  level           VARCHAR(10) NOT NULL COMMENT '一般/较重/紧急',
  trigger_reason  TEXT        DEFAULT NULL,
  trigger_date    DATE        NOT NULL,
  handler_id      BIGINT      DEFAULT NULL,
  handle_status   VARCHAR(10) NOT NULL DEFAULT '待处置',
  handle_note     TEXT        DEFAULT NULL,
  deadline        DATETIME    DEFAULT NULL COMMENT '处置时限',
  closed_at       DATETIME    DEFAULT NULL COMMENT '闭环时间',
  metric_id       BIGINT      DEFAULT NULL COMMENT '关联指标（health_metric.id）',
  response_hours  DECIMAL(6,2) DEFAULT NULL COMMENT '响应时长（小时）',
  escalate_flag   TINYINT     NOT NULL DEFAULT 0 COMMENT '是否已超时升级',
  created_at      DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_alert_status (patient_id, handle_status),
  KEY idx_alert_level (level, trigger_date),
  KEY idx_alert_deadline (handle_status, deadline)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='预警记录表';

CREATE TABLE IF NOT EXISTS alert_rule (
  id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '规则ID',
  disease_id  BIGINT       NOT NULL COMMENT '病种ID（disease.id）',
  alert_type  VARCHAR(20)  NOT NULL DEFAULT '指标异常' COMMENT '预警类型',
  metric_type VARCHAR(20)  NOT NULL COMMENT '指标类型：血压/空腹血糖/餐后血糖/心率等',
  upper_limit DECIMAL(6,2) DEFAULT NULL COMMENT '上限',
  lower_limit DECIMAL(6,2) DEFAULT NULL COMMENT '下限',
  level       VARCHAR(10)  NOT NULL DEFAULT '较重' COMMENT '预警等级：一般/较重/紧急',
  window_days INT          NOT NULL DEFAULT 1 COMMENT '连续超出天数/次数',
  status      VARCHAR(10)  NOT NULL DEFAULT '启用',
  created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_alert_rule (disease_id, metric_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='预警规则表（F6-01）';

CREATE TABLE IF NOT EXISTS ai_record (
  id              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '留痕ID',
  capability      VARCHAR(32)  NOT NULL COMMENT '能力标识：trendExplain 等',
  patient_id      BIGINT       DEFAULT NULL COMMENT '患者ID',
  input_digest    VARCHAR(500) DEFAULT NULL COMMENT '输入摘要（已脱敏）',
  output          TEXT         DEFAULT NULL COMMENT '输出内容',
  basis           TEXT         DEFAULT NULL COMMENT '依据清单',
  duration_ms     BIGINT       DEFAULT NULL COMMENT '耗时（毫秒）',
  status          VARCHAR(10)  NOT NULL COMMENT 'SUCCESS / DEGRADED / FAILED',
  degraded_reason VARCHAR(200) DEFAULT NULL COMMENT '降级原因',
  confirmed_by    BIGINT       DEFAULT NULL COMMENT '确认人（sys_user.id）',
  created_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_ai_patient (patient_id, capability, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='智能能力留痕（F2）';

CREATE TABLE IF NOT EXISTS education (
  id              BIGINT      NOT NULL AUTO_INCREMENT,
  disease_id      BIGINT      NOT NULL,
  title           VARCHAR(64) NOT NULL,
  content         TEXT        DEFAULT NULL,
  material_type   VARCHAR(20) NOT NULL COMMENT '图文/音频/问答',
  read_level      VARCHAR(10) NOT NULL COMMENT '基础/进阶',
  audience        VARCHAR(32) DEFAULT NULL,
  publish_status  VARCHAR(10) NOT NULL DEFAULT '草稿',
  created_at      DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_edu_disease (disease_id, publish_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='健康宣教表';

CREATE TABLE IF NOT EXISTS risk_level_log (
  id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  patient_id   BIGINT       NOT NULL COMMENT '患者ID',
  from_level   VARCHAR(10)  DEFAULT NULL COMMENT '变更前分层',
  to_level     VARCHAR(10)  NOT NULL COMMENT '变更后分层',
  total_score  INT          DEFAULT NULL COMMENT '系统建议分（0-100）',
  factor_json  VARCHAR(512) DEFAULT NULL COMMENT '评分依据摘要',
  reason       VARCHAR(200) DEFAULT NULL COMMENT '变更原因',
  operator     VARCHAR(32)  NOT NULL COMMENT '操作人姓名',
  operator_id  BIGINT       DEFAULT NULL COMMENT '操作人ID',
  created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_rll_patient (patient_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='风险分层变更记录（F1-03）';

CREATE TABLE IF NOT EXISTS patient_family (
  id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  patient_id    BIGINT       NOT NULL COMMENT '患者ID',
  name          VARCHAR(32)  NOT NULL COMMENT '家属姓名',
  relation      VARCHAR(10)  NOT NULL COMMENT '与患者关系：配偶/子女/父母/其他',
  phone         VARCHAR(20)  DEFAULT NULL COMMENT '联系电话',
  is_caregiver  TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '是否主要照护人',
  authorized    TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '是否授权接收提醒并代为反馈',
  remark        VARCHAR(128) DEFAULT NULL COMMENT '备注',
  created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_family_patient (patient_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='患者家属关联（F1-04）';

CREATE TABLE IF NOT EXISTS patient_access_grant (
  id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  patient_id  BIGINT       NOT NULL COMMENT '患者ID',
  user_id     BIGINT       NOT NULL COMMENT '被授权用户ID',
  user_name   VARCHAR(32)  NOT NULL COMMENT '被授权用户姓名',
  purpose     VARCHAR(100) NOT NULL COMMENT '调阅用途',
  expire_at   DATETIME     NOT NULL COMMENT '授权到期时间',
  created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_grant_patient_user (patient_id, user_id, expire_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='跨团队调阅授权（F1-05）';

CREATE TABLE IF NOT EXISTS patient_access_log (
  id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  patient_id  BIGINT       NOT NULL COMMENT '患者ID',
  user_id     BIGINT       DEFAULT NULL COMMENT '调阅人ID',
  user_name   VARCHAR(32)  NOT NULL COMMENT '调阅人姓名',
  role_code   VARCHAR(20)  DEFAULT NULL COMMENT '调阅人角色',
  team_name   VARCHAR(32)  DEFAULT NULL COMMENT '调阅人团队',
  access_type VARCHAR(20)  NOT NULL COMMENT '调阅类型：团队内/跨团队授权/管理员',
  purpose     VARCHAR(100) DEFAULT NULL COMMENT '用途（跨团队时有值）',
  created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_log_patient (patient_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='档案调阅记录（F1-05）';

CREATE TABLE IF NOT EXISTS followup_spec (
  id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  disease_id  BIGINT       NOT NULL COMMENT '病种ID',
  risk_level  VARCHAR(10)  NOT NULL COMMENT '风险分层',
  freq_days   INT          NOT NULL COMMENT '随访间隔天数',
  way         VARCHAR(20)  NOT NULL COMMENT '随访方式：门诊随访/电话随访/上门随访',
  items       VARCHAR(200) DEFAULT NULL COMMENT '必查项目，顿号分隔',
  enabled     TINYINT(1)   NOT NULL DEFAULT 1 COMMENT '是否启用',
  updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_spec_disease_level (disease_id, risk_level)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='随访规范配置（F3-01）';

CREATE TABLE IF NOT EXISTS followup_lost_log (
  id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  patient_id    BIGINT       NOT NULL COMMENT '患者ID',
  plan_id       BIGINT       DEFAULT NULL COMMENT '随访计划ID',
  disease_id    BIGINT       DEFAULT NULL COMMENT '病种ID',
  plan_date     DATE         DEFAULT NULL COMMENT '计划随访日期',
  overdue_days  INT          DEFAULT NULL COMMENT '超期天数',
  action        VARCHAR(10)  NOT NULL COMMENT '动作：标记失访/恢复',
  operator      VARCHAR(32)  DEFAULT NULL COMMENT '操作人（定时任务为 system）',
  created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_lost_patient (patient_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='失访标记与恢复记录（F3-05）';

CREATE TABLE IF NOT EXISTS followup_plan_change (
  id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  plan_id     BIGINT       NOT NULL COMMENT '随访计划ID',
  patient_id  BIGINT       NOT NULL COMMENT '患者ID',
  from_date   DATE         DEFAULT NULL COMMENT '原下次随访日期',
  to_date     DATE         DEFAULT NULL COMMENT '新下次随访日期',
  from_freq   VARCHAR(20)  DEFAULT NULL COMMENT '原频次',
  to_freq     VARCHAR(20)  DEFAULT NULL COMMENT '新频次',
  from_way    VARCHAR(20)  DEFAULT NULL COMMENT '原随访方式',
  to_way      VARCHAR(20)  DEFAULT NULL COMMENT '新随访方式',
  reason      VARCHAR(200) NOT NULL COMMENT '调整原因',
  operator    VARCHAR(32)  DEFAULT NULL COMMENT '操作人',
  created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_change_plan (plan_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='随访计划调整留痕（F3-04）';

CREATE TABLE IF NOT EXISTS sys_user (
  id          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '用户ID',
  username    VARCHAR(32) NOT NULL COMMENT '登录账号',
  password    VARCHAR(100) NOT NULL COMMENT 'BCrypt 密码哈希',
  real_name   VARCHAR(32) NOT NULL,
  role_code   VARCHAR(20) NOT NULL COMMENT 'DOCTOR/NURSE/PH/ADMIN',
  team_name   VARCHAR(32) DEFAULT NULL,
  status      TINYINT(1)  NOT NULL DEFAULT 1 COMMENT '1 启用 0 停用',
  created_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统用户（登录用）';
