-- ---------------------------------------------------------------
-- F2 指标记录 · 表扩展与 AI 留痕（独立脚本，不改公共建库脚本）
-- 说明：
--   1) 血压需要收缩压/舒张压两个原始值，追加 metric_value2；
--   2) recorder_id 记录录入人（sys_user.id），alert_id 关联自动生成的预警；
--   3) ai_record 保存趋势解读的输入摘要、输出、依据与降级原因（设计 12.4 留痕）；
--   4) 新建库已包含于 docker/mysql/init/01-schema.sql；已有库执行本脚本即可，
--      MySQL 8.0 无 ADD COLUMN IF NOT EXISTS，重复执行报 Duplicate column 属预期。
-- ---------------------------------------------------------------

USE med_cdm;

ALTER TABLE health_metric
  ADD COLUMN metric_value2 DECIMAL(6,2) NULL COMMENT '舒张压（仅血压使用）' AFTER metric_value,
  ADD COLUMN recorder_id    BIGINT      NULL COMMENT '录入人（sys_user.id）' AFTER abnormal_flag,
  ADD COLUMN alert_id       BIGINT      NULL COMMENT '关联预警（alert.id）' AFTER recorder_id,
  ADD KEY idx_metric_abnormal (patient_id, metric_type, abnormal_flag, measure_date);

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
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '智能能力留痕（F2）';
