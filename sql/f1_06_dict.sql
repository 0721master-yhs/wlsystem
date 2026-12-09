-- ---------------------------------------------------------------
-- F1-06 数据字典（公共基础）· 增量脚本
-- 适用：已经执行过 docker/mysql/init/01-schema.sql 的库（不重建数据）
-- 用法：mysql -h127.0.0.1 -P3307 -umed -pmed123456 med_cdm < sql/f1_06_dict.sql
-- 说明：
--   1) 本文件的表结构与 docker/mysql/init/01-schema.sql 保持一致；
--   2) 全部语句幂等（IF NOT EXISTS / ON DUPLICATE KEY UPDATE），可重复执行；
--   3) 新环境直接跑 init 脚本即可，不需要再执行本文件。
-- ---------------------------------------------------------------

CREATE TABLE IF NOT EXISTS sys_dict_type (
  dict_type   VARCHAR(32)  NOT NULL COMMENT '类型编码，如 risk_level',
  type_name   VARCHAR(64)  NOT NULL COMMENT '类型名称，如 风险分层',
  sort_no     INT          NOT NULL DEFAULT 0 COMMENT '显示顺序',
  remark      VARCHAR(200) DEFAULT NULL COMMENT '用途说明',
  created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (dict_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='数据字典类型（F1-06）';

CREATE TABLE IF NOT EXISTS sys_dict (
  id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '字典项ID',
  dict_type   VARCHAR(32)  NOT NULL COMMENT '所属类型',
  dict_code   VARCHAR(64)  NOT NULL COMMENT '取值（业务表存这个）',
  dict_label  VARCHAR(64)  NOT NULL COMMENT '显示名称',
  sort_no     INT          NOT NULL DEFAULT 0 COMMENT '同类型内排序',
  status      TINYINT(1)   NOT NULL DEFAULT 1 COMMENT '1 启用 0 停用',
  remark      VARCHAR(200) DEFAULT NULL,
  created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_dict_type_code (dict_type, dict_code),
  KEY idx_dict_type_status (dict_type, status, sort_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='数据字典项（F1-06）';

INSERT INTO sys_dict_type (dict_type, type_name, sort_no, remark) VALUES
  ('risk_level',     '风险分层',    10, '与 patient.risk_level 一致，F1-03 分层结果'),
  ('patient_status', '档案状态',    20, '与 patient.status 一致'),
  ('gender',         '性别',        30, '建档必填'),
  ('followup_way',   '随访方式',    40, '与 followup_plan.way、followup_task 一致'),
  ('alert_type',     '预警类型',    50, '与 alert.alert_type 一致'),
  ('alert_level',    '预警等级',    60, '与 alert.level 一致'),
  ('adherence',      '服药依从性',  70, '与 followup_record.compliance、medication.adherence_level 一致')
ON DUPLICATE KEY UPDATE type_name = VALUES(type_name), sort_no = VALUES(sort_no), remark = VALUES(remark);

INSERT INTO sys_dict (dict_type, dict_code, dict_label, sort_no, remark) VALUES
  ('risk_level',     '低危',        '低危',       1, NULL),
  ('risk_level',     '中危',        '中危',       2, NULL),
  ('risk_level',     '高危',        '高危',       3, NULL),
  ('risk_level',     '极高危',      '极高危',     4, NULL),
  ('patient_status', '在管',        '在管',       1, NULL),
  ('patient_status', '失访',        '失访',       2, '超随访窗口且联系不上，由护士确认'),
  ('patient_status', '转出',        '转出',       3, NULL),
  ('gender',         '男',          '男',         1, NULL),
  ('gender',         '女',          '女',         2, NULL),
  ('followup_way',   '门诊随访',    '门诊随访',   1, NULL),
  ('followup_way',   '电话随访',    '电话随访',   2, '最常用，护士按任务清单拨打'),
  ('followup_way',   '上门随访',    '上门随访',   3, '高危/极高危患者'),
  ('alert_type',     '指标异常',    '指标异常',   1, '单次或连续超标'),
  ('alert_type',     '失访',        '失访',       2, NULL),
  ('alert_type',     '漏服药',      '漏服药',     3, NULL),
  ('alert_type',     '连续未测量',  '连续未测量', 4, NULL),
  ('alert_level',    '一般',        '一般',       1, '48 小时内复核'),
  ('alert_level',    '较重',        '较重',       2, '24 小时内处置'),
  ('alert_level',    '紧急',        '紧急',       3, '直接分派家庭医生'),
  ('adherence',      '规律',        '规律',       1, NULL),
  ('adherence',      '间断',        '间断',       2, NULL),
  ('adherence',      '不服药',      '不服药',     3, '需重点跟进')
ON DUPLICATE KEY UPDATE dict_label = VALUES(dict_label), sort_no = VALUES(sort_no), remark = VALUES(remark);
