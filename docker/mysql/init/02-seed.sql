-- ---------------------------------------------------------------
-- 基础数据：病种与家庭医生（演示账号由后端首次启动时自动写入）
-- ---------------------------------------------------------------

INSERT INTO disease (disease_code, disease_name, manage_type, followup_freq, status) VALUES
  ('HYP', '高血压', '高血压', '每季度 1 次', '启用'),
  ('T2DM', '2 型糖尿病', '糖尿病', '每季度 1 次', '启用'),
  ('COPD', '慢阻肺', '慢阻肺', '每 2 月 1 次', '启用'),
  ('CHD', '冠心病', '冠心病', '每季度 1 次', '启用'),
  ('STROKE', '脑卒中后遗症', '脑卒中', '每月 1 次', '启用')
ON DUPLICATE KEY UPDATE disease_name = VALUES(disease_name);

INSERT INTO doctor (doctor_no, name, title, team_name, phone, max_patients, status) VALUES
  ('D001', '雍华松', '主治医师', '三团队', '13800000001', 300, '在岗'),
  ('D002', '黄德亮', '主治医师', '三团队', '13800000002', 300, '在岗'),
  ('D003', '唐鑫', '住院医师', '三团队', '13800000003', 200, '在岗'),
  ('D004', '杨涛', '住院医师', '二团队', '13800000004', 200, '在岗'),
  ('D005', '蒋齐洋', '主治医师', '管理组', '13800000005', 100, '在岗')
ON DUPLICATE KEY UPDATE name = VALUES(name);


-- F3-01 默认随访规范（按病种 + 分层）
INSERT INTO followup_spec (disease_id, risk_level, freq_days, way, items) VALUES
  (1, '极高危', 30,  '门诊随访', '血压、用药、症状、肾功能'),
  (1, '高危',   60,  '电话随访', '血压、用药、症状'),
  (1, '中危',   90,  '电话随访', '血压、用药'),
  (1, '低危',   180, '电话随访', '血压'),
  (2, '极高危', 30,  '门诊随访', '空腹血糖、糖化血红蛋白、足背动脉'),
  (2, '高危',   60,  '门诊随访', '空腹血糖、足背动脉'),
  (2, '中危',   90,  '电话随访', '空腹血糖、用药'),
  (2, '低危',   180, '电话随访', '空腹血糖'),
  (3, '高危',   60,  '上门随访', '肺功能、吸烟史、急性加重次数'),
  (3, '中危',   90,  '电话随访', '症状、用药'),
  (4, '高危',   60,  '门诊随访', '血压、血脂、心功能'),
  (5, '极高危', 30,  '上门随访', '肌力、吞咽、压疮风险')
ON DUPLICATE KEY UPDATE freq_days = VALUES(freq_days), way = VALUES(way), items = VALUES(items);

-- F6-01 默认预警规则（按病种 + 指标）
INSERT INTO alert_rule (disease_id, alert_type, metric_type, upper_limit, lower_limit, level, window_days, status) VALUES
  (1, '指标异常', '血压',     140, 90,  '较重', 3, '启用'),
  (1, '指标异常', '心率',     100, 60,  '一般', 1, '启用'),
  (2, '指标异常', '空腹血糖', 7.0, 3.9, '较重', 3, '启用'),
  (2, '指标异常', '餐后血糖', 10.0, 3.9, '一般', 1, '启用'),
  (4, '指标异常', '血压',     140, 90,  '较重', 3, '启用')
ON DUPLICATE KEY UPDATE upper_limit = VALUES(upper_limit), lower_limit = VALUES(lower_limit),
                        level = VALUES(level), window_days = VALUES(window_days);
