-- ---------------------------------------------------------------
-- 数据库增量迁移脚本（2026-12-09）
--
-- 背景：多个功能在 docker/mysql/init/01-schema.sql 里给已有表「追加了列」，
-- 但 CREATE TABLE IF NOT EXISTS 对已存在的表不会加列，导致旧库启动不报错、
-- 一调用新接口就 500（本次合并 F2/F6 时实际踩到：alert.response_hours 等）。
--
-- 用法（已建过库的环境执行一次即可，可重复执行）：
--   mysql -h127.0.0.1 -P3306 -uroot -p med_cdm < sql/alter_2026-12-09.sql
--
-- 新环境不需要执行本文件：直接跑 docker/mysql/init/01-schema.sql 即可。
-- ---------------------------------------------------------------

DROP PROCEDURE IF EXISTS sp_add_column_if_missing;

DELIMITER $$
CREATE PROCEDURE sp_add_column_if_missing(
    IN p_table VARCHAR(64),
    IN p_column VARCHAR(64),
    IN p_definition VARCHAR(500)
)
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE()
          AND TABLE_NAME = p_table
          AND COLUMN_NAME = p_column
    ) THEN
        SET @ddl = CONCAT('ALTER TABLE `', p_table, '` ADD COLUMN `', p_column, '` ', p_definition);
        PREPARE stmt FROM @ddl;
        EXECUTE stmt;
        DEALLOCATE PREPARE stmt;
    END IF;
END$$
DELIMITER ;

-- ---------- F2 指标记录 ----------
CALL sp_add_column_if_missing('health_metric', 'metric_value2',
    'DECIMAL(6,2) DEFAULT NULL COMMENT ''舒张压（仅血压使用）'' AFTER metric_value');
CALL sp_add_column_if_missing('health_metric', 'recorder_id',
    'BIGINT DEFAULT NULL COMMENT ''录入人（sys_user.id）''');
CALL sp_add_column_if_missing('health_metric', 'alert_id',
    'BIGINT DEFAULT NULL COMMENT ''关联预警（alert.id）''');

-- ---------- F6 预警干预 ----------
CALL sp_add_column_if_missing('alert', 'deadline',
    'DATETIME DEFAULT NULL COMMENT ''处置时限''');
CALL sp_add_column_if_missing('alert', 'closed_at',
    'DATETIME DEFAULT NULL COMMENT ''闭环时间''');
CALL sp_add_column_if_missing('alert', 'metric_id',
    'BIGINT DEFAULT NULL COMMENT ''关联指标（health_metric.id）''');
CALL sp_add_column_if_missing('alert', 'response_hours',
    'DECIMAL(6,2) DEFAULT NULL COMMENT ''响应时长（小时）''');
CALL sp_add_column_if_missing('alert', 'escalate_flag',
    'TINYINT NOT NULL DEFAULT 0 COMMENT ''是否已超时升级''');

DROP PROCEDURE IF EXISTS sp_add_column_if_missing;

-- ---------------------------------------------------------------
-- 校验（执行后应返回 8 行）
--   SELECT TABLE_NAME, COLUMN_NAME FROM information_schema.COLUMNS
--   WHERE TABLE_SCHEMA = DATABASE()
--     AND ((TABLE_NAME = 'health_metric' AND COLUMN_NAME IN ('metric_value2','recorder_id','alert_id'))
--       OR (TABLE_NAME = 'alert' AND COLUMN_NAME IN ('deadline','closed_at','metric_id','response_hours','escalate_flag')));
-- ---------------------------------------------------------------
