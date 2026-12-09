-- 注：本文件的建表语句已并入 docker/mysql/init/01-schema.sql（2026-12-09，公共基础 F1-06 整理建库脚本）。
-- 新建环境执行 docker compose up -d 时会自动建好，不需要再单独跑本文件；
-- 本文件保留给"已经建过库"的环境做增量补表。

-- ---------------------------------------------------------------
-- F7-04 阅读反馈 · 表扩展脚本（独立文件，不修改 f7_03_push.sql）
-- 说明：
--   1) 基础表 edu_push_record 由 F7-03 的 sql/f7_03_push.sql 创建；
--   2) 本脚本只为阅读反馈追加三列：首次阅读时间、累计阅读时长、收藏标记；
--   3) first_read_at 为空即视为未读，与 status='UNREAD' 口径一致；
--   4) 幂等：MySQL 8.0 无 ADD COLUMN IF NOT EXISTS，重复执行会报
--      Duplicate column，属预期，按需跳过即可。
-- ---------------------------------------------------------------

ALTER TABLE edu_push_record
  ADD COLUMN first_read_at     DATETIME NULL COMMENT '首次阅读时间（空=未读，仅首次回执写入）' AFTER status,
  ADD COLUMN read_duration_sec INT NOT NULL DEFAULT 0 COMMENT '累计阅读时长（秒）' AFTER first_read_at,
  ADD COLUMN favorited         TINYINT NOT NULL DEFAULT 0 COMMENT '是否收藏：0否/1是' AFTER read_duration_sec;
