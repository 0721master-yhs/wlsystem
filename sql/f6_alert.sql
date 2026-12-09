-- ---------------------------------------------------------------
-- F6 预警干预 · 表扩展与规则配置（独立脚本，不改公共建库脚本）
-- 说明：
--   1) alert 追加处置时限、闭环时间、关联指标、响应时长与升级标记；
--   2) alert_rule 按「病种 × 指标」维护阈值、等级与连续次数；
--   3) 新建库已包含于 docker/mysql/init/01-schema.sql；已有库执行本脚本即可，
--      MySQL 8.0 无 ADD COLUMN IF NOT EXISTS，重复执行报 Duplicate column 属预期。
-- ---------------------------------------------------------------

USE med_cdm;

ALTER TABLE alert
  ADD COLUMN deadline       DATETIME     NULL COMMENT '处置时限' AFTER handle_note,
  ADD COLUMN closed_at      DATETIME     NULL COMMENT '闭环时间' AFTER deadline,
  ADD COLUMN metric_id      BIGINT       NULL COMMENT '关联指标（health_metric.id）' AFTER closed_at,
  ADD COLUMN response_hours DECIMAL(6,2) NULL COMMENT '响应时长（小时）' AFTER metric_id,
  ADD COLUMN escalate_flag  TINYINT      NOT NULL DEFAULT 0 COMMENT '是否已超时升级' AFTER response_hours,
  ADD KEY idx_alert_deadline (handle_status, deadline);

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
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '预警规则表（F6-01）';

INSERT INTO alert_rule (disease_id, alert_type, metric_type, upper_limit, lower_limit, level, window_days, status)
VALUES
  (1, '指标异常', '血压',     140, 90,  '较重', 3, '启用'),
  (1, '指标异常', '心率',     100, 60,  '一般', 1, '启用'),
  (2, '指标异常', '空腹血糖', 7.0, 3.9, '较重', 3, '启用'),
  (2, '指标异常', '餐后血糖', 10.0, 3.9, '一般', 1, '启用'),
  (4, '指标异常', '血压',     140, 90,  '较重', 3, '启用')
ON DUPLICATE KEY UPDATE upper_limit = VALUES(upper_limit), lower_limit = VALUES(lower_limit),
                        level = VALUES(level), window_days = VALUES(window_days);
