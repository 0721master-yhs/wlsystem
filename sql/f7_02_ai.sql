-- ---------------------------------------------------------------
-- F7-02 AI 宣教生成 · 建表脚本（独立文件，不修改公共建库脚本）
-- 说明：
--   1) 每次生成新建一条草稿记录，不覆盖旧草稿（契约 §1.1 规则 3）；
--   2) status 口径：DRAFT 草稿 / APPROVED 已审核推送；草稿不进推送名单；
--   3) material_id / record_id 在审核通过（approve）后回填：
--      approve 会按患者病种生成一篇「已发布」资料并调 F7-03 推送链路
--      写入 edu_push_record，record_id 即推送记录 id（契约 §1.2 出参）；
--   4) 生成文案依赖唐鑫的 AiAssistService，就绪前由
--      module/edu/service/AiGenerateMockTemplates.java 提供固定模板。
-- ---------------------------------------------------------------

CREATE TABLE IF NOT EXISTS edu_ai_draft (
  id          BIGINT      NOT NULL AUTO_INCREMENT COMMENT 'AI 生成记录ID（aiGenId）',
  patient_id  BIGINT      NOT NULL COMMENT '患者ID（patient.id）',
  difficulty  VARCHAR(10) NOT NULL COMMENT '阅读难度：BASIC 基础 / ADVANCED 进阶',
  content     TEXT        DEFAULT NULL COMMENT '生成内容（含智能生成标注行，≤300 字）',
  status      VARCHAR(10) NOT NULL DEFAULT 'DRAFT' COMMENT '状态：DRAFT 草稿 / APPROVED 已审核推送',
  material_id BIGINT      DEFAULT NULL COMMENT '审核通过后生成的资料ID（edu_material.id）',
  record_id   BIGINT      DEFAULT NULL COMMENT '审核通过后的推送记录ID（edu_push_record.id）',
  creator_id  BIGINT      NOT NULL COMMENT '操作人（sys_user.id）',
  created_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '生成时间',
  PRIMARY KEY (id),
  KEY idx_ai_patient (patient_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI 宣教生成草稿表（F7-02）';
