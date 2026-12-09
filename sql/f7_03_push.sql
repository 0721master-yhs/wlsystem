-- 注：本文件的建表语句已并入 docker/mysql/init/01-schema.sql（2026-12-09，公共基础 F1-06 整理建库脚本）。
-- 新建环境执行 docker compose up -d 时会自动建好，不需要再单独跑本文件；
-- 本文件保留给"已经建过库"的环境做增量补表。

-- ---------------------------------------------------------------
-- F7-03 按病种推送 · 建表脚本（独立文件，不修改公共建库脚本）
-- 说明：
--   1) 一次推送操作 = 一个推送批次，批次内每位在管患者一条记录，
--      push_id 为批次号（取推送时刻的毫秒时间戳，同批次共享）；
--   2) status 口径（与主窗口 / 窗口③ F7-04 对齐）：
--      UNREAD 未读 / READ 已读，阅读回执由 F7-04 更新；
--   3) receiver 代收人：家属代患者接收时由患者端阅读环节回填，
--      推送生成时为空；
--   4) 外键关系在应用层校验，此处只建索引，不建物理外键。
-- ---------------------------------------------------------------

CREATE TABLE IF NOT EXISTS edu_push_record (
  id          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '记录ID',
  push_id     BIGINT      NOT NULL COMMENT '推送批次号（同一次推送的所有记录共享）',
  material_id BIGINT      NOT NULL COMMENT '资料ID（edu_material.id）',
  patient_id  BIGINT      NOT NULL COMMENT '患者ID（patient.id）',
  pushed_at   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '推送时间',
  status      VARCHAR(10) NOT NULL DEFAULT 'UNREAD' COMMENT '阅读状态：UNREAD未读/READ已读',
  receiver    VARCHAR(32) DEFAULT NULL COMMENT '代收人（家属代收时回填）',
  PRIMARY KEY (id),
  KEY idx_push_material (material_id, push_id),
  KEY idx_push_patient (patient_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='宣教推送记录表（F7-03）';
