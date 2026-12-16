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

-- F1-06 数据字典初始数据（8 类，与 patient/alert/followup 等表的取值口径一致）
INSERT INTO sys_dict_type (dict_type, type_name, sort_no, remark) VALUES
  ('risk_level',     '风险分层',    10, '与 patient.risk_level 一致，F1-03 分层结果'),
  ('patient_status', '档案状态',    20, '与 patient.status 一致'),
  ('gender',         '性别',        30, '建档必填'),
  ('followup_way',   '随访方式',    40, '与 followup_plan.way、followup_task 一致'),
  ('alert_type',     '预警类型',    50, '与 alert.alert_type 一致'),
  ('alert_level',    '预警等级',    60, '与 alert.level 一致'),
  ('adherence',      '服药依从性',  70, '与 followup_record.compliance、medication.adherence_level 一致'),
  ('metric_type',    '指标类型',    80, '与 health_metric.metric_type 一致，F2 指标录入与筛选')
ON DUPLICATE KEY UPDATE type_name = VALUES(type_name), sort_no = VALUES(sort_no), remark = VALUES(remark);

INSERT INTO sys_dict (dict_type, dict_code, dict_label, sort_no, remark) VALUES
  ('risk_level',     '低危',        '低危',       1, NULL),
  ('risk_level',     '中危',        '中危',       2, NULL),
  ('risk_level',     '高危',        '高危',       3, NULL),
  ('risk_level',     '极高危',      '极高危',     4, NULL),
  ('patient_status', '在管',        '在管',       1, NULL),
  ('patient_status', '失访',        '失访',       2, '超随访窗口且联系不上，由护士确认'),
  ('patient_status', '转出',        '转出',       3, NULL),
  ('gender',         '男',          '男',         1, NULL),
  ('gender',         '女',          '女',         2, NULL),
  ('followup_way',   '门诊随访',    '门诊随访',   1, NULL),
  ('followup_way',   '电话随访',    '电话随访',   2, '最常用，护士按任务清单拨打'),
  ('followup_way',   '上门随访',    '上门随访',   3, '高危/极高危患者'),
  ('followup_way',   '集中随访',    '集中随访',   4, '社区集中随访活动'),
  ('alert_type',     '指标异常',    '指标异常',   1, '单次或连续超标'),
  ('alert_type',     '失访',        '失访',       2, NULL),
  ('alert_type',     '漏服药',      '漏服药',     3, NULL),
  ('alert_type',     '连续未测量',  '连续未测量', 4, NULL),
  ('alert_level',    '一般',        '一般',       1, '48 小时内复核'),
  ('alert_level',    '较重',        '较重',       2, '24 小时内处置'),
  ('alert_level',    '紧急',        '紧急',       3, '直接分派家庭医生'),
  ('adherence',      '规律',        '规律',       1, NULL),
  ('adherence',      '间断',        '间断',       2, NULL),
  ('adherence',      '不服药',      '不服药',     3, '需重点跟进'),
  ('metric_type',    '血压',        '血压',       1, '收缩压/舒张压成对录入'),
  ('metric_type',    '空腹血糖',    '空腹血糖',   2, NULL),
  ('metric_type',    '餐后血糖',    '餐后血糖',   3, NULL),
  ('metric_type',    '糖化血红蛋白','糖化血红蛋白', 4, NULL),
  ('metric_type',    '体重',        '体重',       5, NULL),
  ('metric_type',    '体重指数',    '体重指数',   6, NULL),
  ('metric_type',    '心率',        '心率',       7, NULL)
ON DUPLICATE KEY UPDATE dict_label = VALUES(dict_label), sort_no = VALUES(sort_no), remark = VALUES(remark);
