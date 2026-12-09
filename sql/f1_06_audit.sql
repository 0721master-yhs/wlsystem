-- ============================================================
-- F1-06 操作审计（增量脚本，可重复执行）
-- 谁在什么时间、从哪个 IP、对哪个对象做了什么，成功与否
-- ============================================================

CREATE TABLE IF NOT EXISTS sys_audit_log (
  id           BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
  user_id      BIGINT        DEFAULT NULL COMMENT '操作人ID',
  username     VARCHAR(64)   DEFAULT NULL COMMENT '操作人账号',
  real_name    VARCHAR(64)   DEFAULT NULL COMMENT '操作人姓名',
  role_code    VARCHAR(20)   DEFAULT NULL COMMENT '操作人角色',
  team_name    VARCHAR(64)   DEFAULT NULL COMMENT '操作人团队',
  module       VARCHAR(32)   NOT NULL COMMENT '模块：档案/字典/审计/认证',
  action       VARCHAR(32)   NOT NULL COMMENT '操作：新增/修改/停用/导出/登录',
  biz_type     VARCHAR(32)   DEFAULT NULL COMMENT '对象类型',
  biz_id       VARCHAR(64)   DEFAULT NULL COMMENT '对象ID',
  method       VARCHAR(8)    NOT NULL COMMENT 'HTTP 方法',
  uri          VARCHAR(200)  NOT NULL COMMENT '请求路径（不含参数值）',
  query_string VARCHAR(500)  DEFAULT NULL COMMENT '查询条件（敏感字段已剔除）',
  ip           VARCHAR(64)   DEFAULT NULL COMMENT '来源IP（已打码）',
  status       INT           NOT NULL COMMENT 'HTTP 状态码',
  success      TINYINT       NOT NULL DEFAULT 1 COMMENT '1 成功 0 失败',
  error_msg    VARCHAR(500)  DEFAULT NULL COMMENT '失败原因',
  cost_ms      INT           DEFAULT NULL COMMENT '耗时（毫秒）',
  created_at   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发生时间',
  PRIMARY KEY (id),
  KEY idx_audit_created (created_at),
  KEY idx_audit_user (user_id, created_at),
  KEY idx_audit_module (module, action)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='操作审计日志（F1-06）';
