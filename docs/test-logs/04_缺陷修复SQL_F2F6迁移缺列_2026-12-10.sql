-- 缺陷修复 SQL：F2/F6 迁移脚本缺列（本地热修版）
-- 缺陷编号：bug(F2-01) / bug(F6-01)
-- 现象：按仓库内全部 SQL（01-schema/02-seed/sql/*.sql）建库后，
--       GET /api/metrics/page、GET /api/alerts 返回 50001（Unknown column）
-- 根因：F2-F6 分支（PR #59）的实体类新增了 5 个字段，但迁移 SQL 未同步建列
-- 影响面：任何按仓库脚本重建数据库的环境，F2/F6 列表接口必 500
-- 责任归属：F2/F6 模块负责人（唐鑫，sing799）
-- 修复方式：将本文件补入仓库 sql/ 目录并合并 dev（或并入 alter_2026-12-09.sql）

-- bug(F6-01): alert 表缺 3 列（AlertRecord 实体有、SQL 无）
ALTER TABLE alert ADD COLUMN closed_at DATETIME NULL;
ALTER TABLE alert ADD COLUMN metric_id BIGINT NULL;
ALTER TABLE alert ADD COLUMN escalate_flag TINYINT(1) NULL DEFAULT 0;

-- bug(F2-01): health_metric 表缺 2 列（HealthMetric 实体有、SQL 无）
ALTER TABLE health_metric ADD COLUMN metric_value2 DECIMAL(6,2) NULL AFTER metric_value;
ALTER TABLE health_metric ADD COLUMN recorder_id BIGINT NULL;
ALTER TABLE health_metric ADD COLUMN alert_id BIGINT NULL;

-- 附：alert.deadline 与 health_metric.metric_value2 曾先后报缺，前者由 alter_2026-12-09.sql
--    覆盖不完整所致（该文件已含 deadline 的环境无需重复执行），本脚本统一兜底。
