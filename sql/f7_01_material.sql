-- 注：本文件的建表语句已并入 docker/mysql/init/01-schema.sql（2026-12-09，公共基础 F1-06 整理建库脚本）。
-- 新建环境执行 docker compose up -d 时会自动建好，不需要再单独跑本文件；
-- 本文件保留给"已经建过库"的环境做增量补表。

-- ---------------------------------------------------------------
-- F7-01 资料库管理 · 建表脚本（独立文件，不修改公共建库脚本）
-- 说明：
--   1) 业务侧使用 edu_material（含创建人、状态流转），公共脚本中的
--      education 表保留不动，避免影响其他模块；
--   2) 外键关系在应用层校验，此处只建索引，不建物理外键；
--   3) 状态流转：草稿 → 待审核 → 已发布，仅允许单向推进。
-- ---------------------------------------------------------------

CREATE TABLE IF NOT EXISTS edu_material (
  id             BIGINT       NOT NULL AUTO_INCREMENT COMMENT '资料ID',
  title          VARCHAR(64)  NOT NULL COMMENT '标题',
  disease_id     BIGINT       NOT NULL COMMENT '适用病种（disease.id）',
  material_type  VARCHAR(20)  NOT NULL COMMENT '类型：图文/音频/问答',
  read_level     VARCHAR(10)  NOT NULL COMMENT '阅读难度：基础/进阶',
  publish_status VARCHAR(10)  NOT NULL DEFAULT '草稿' COMMENT '状态：草稿/待审核/已发布',
  content        TEXT         DEFAULT NULL COMMENT '内容',
  creator_id     BIGINT       NOT NULL COMMENT '创建人（sys_user.id）',
  created_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  KEY idx_material_disease (disease_id, publish_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='健康教育资料库表（F7-01）';
