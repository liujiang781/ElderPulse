-- ============================================================
-- 颐脉 ElderPulse｜样例数据脚本
-- 运行前先执行 schema.sql。
-- 全部为虚构演示数据：两位老人、两位医生、一位家属、一位管理员。
-- 测试账号统一密码：ElderPulse@2026（BCrypt 加盐哈希，每个账号盐不同）。
-- 该密码仅用于课程演示，不得用于生产环境。
-- ============================================================

USE elder_pulse;
START TRANSACTION;

-- ------------------------------------------------------------
-- 1. 用户（user_id 固定，便于接口样例和测试用例引用）
-- ------------------------------------------------------------
INSERT INTO sys_user (user_id, username, password_hash, real_name, role, phone, id_card_no, status) VALUES
(1, 'doc_zhang',   '$2b$10$OP2AHEqNLgZzXpiW/nQRI.H5HIcN7ktAyV./ekdLct6vL2N0ipUPC', '张伟',   'DOCTOR', '13800000001', 'DEMO-0001', 1),
(2, 'doc_li',      '$2b$10$SjKKhi8S0U4hcCv0VBvEEuaH1PEtnycJbMvanpxajKSTE2/ufL5VK', '李娜',   'DOCTOR', '13800000002', 'DEMO-0002', 1),
(3, 'elder_wang',  '$2b$10$LNs2hQ5SdaLTTTqbaZ7vJOr4oB.c09gaD4VsUX/Q61wZbrirwfc.O', '王建国', 'ELDER',  '13800000003', 'DEMO-0003', 1),
(4, 'elder_zhao',  '$2b$10$PmcR1ZuqyOR/RnQU8/.AoukqK65v4E8FMcXknbY1Kv4znIgSZFAbK', '赵秀兰', 'ELDER',  '13800000004', 'DEMO-0004', 1),
(5, 'family_chen', '$2b$10$jpTafo2o4dI983KcNr50POAmYjBCswZyTyFFXa9eL6rW3sCXy4vZe', '陈晓',   'FAMILY', '13800000005', 'DEMO-0005', 1),
(6, 'admin',       '$2b$10$zdgmv4EVM9dxV4DLOWG0kOOJN2CAdizqJrgT.NeC62k1eDkvpkXA6', '管理员', 'ADMIN',  '13800000006', 'DEMO-0006', 1),
(7, 'disabled_demo', '$2a$10$YvoK3EtdaNFRnovRI78g5uJ/MCkdbqSMtvJjIQlKywszueiT2OQY.', '已停用演示账号', 'FAMILY', '13800000007', 'DEMO-0007', 0);

-- ------------------------------------------------------------
-- 2. 家庭绑定（陈晓只绑定王建国；与赵秀兰的绑定已解除）
-- ------------------------------------------------------------
INSERT INTO family_binding (binding_id, family_user_id, elder_user_id, status) VALUES
(1, 5, 3, 1),
(2, 5, 4, 0);

-- ------------------------------------------------------------
-- 3. 医患分配（张伟负责王建国，李娜负责赵秀兰；李娜与王建国的关系已解除）
-- ------------------------------------------------------------
INSERT INTO doctor_elder (assignment_id, doctor_user_id, elder_user_id, status) VALUES
(1, 1, 3, 1),
(2, 2, 4, 1),
(3, 2, 3, 0);

-- ------------------------------------------------------------
-- 4. 老人健康档案
-- ------------------------------------------------------------
INSERT INTO elder_profile (profile_id, elder_user_id, medical_history, allergy_history, blood_type, height_cm, updated_by) VALUES
(1, 3, '高血压病史五年，规律服药', '青霉素过敏', 'A', 170.0, 1),
(2, 4, '空腹血糖偏高，饮食控制中', '无已知过敏史', 'B', 158.0, 2);

-- ------------------------------------------------------------
-- 5. 指标字典（单位只在此定义）
-- ------------------------------------------------------------
INSERT INTO metric_dict (metric_id, metric_code, metric_name, unit, input_min, input_max, status) VALUES
(1, 'SYS_BP',  '收缩压',   'mmHg',    50.00, 260.00, 1),
(2, 'DIA_BP',  '舒张压',   'mmHg',    30.00, 160.00, 1),
(3, 'GLU',     '空腹血糖', 'mmol/L',   1.00,  33.00, 1),
(4, 'HR',      '心率',     'bpm',     30.00, 220.00, 1),
(5, 'WEIGHT',  '体重',     'kg',      20.00, 250.00, 1);

-- ------------------------------------------------------------
-- 6. 阈值配置（王建国：收缩压 90~140、血糖 3.9~7.0；赵秀兰：收缩压 95~145）
-- 舒张压、心率、体重不配置，用于验证"无配置"情形。
-- ------------------------------------------------------------
INSERT INTO threshold_config (config_id, elder_user_id, metric_id, lower_limit, upper_limit, set_by) VALUES
(1, 3, 1,  90.00, 140.00, 1),
(2, 3, 3,   3.90,   7.00, 1),
(3, 4, 1,  95.00, 145.00, 2);

-- ------------------------------------------------------------
-- 7. 健康数据记录（覆盖三来源、边界值、刚越界、无配置）
-- 王建国收缩压 6 条：128、135、140、141、85、132，手算均值 126.83。
-- ------------------------------------------------------------
INSERT INTO health_record
(record_id, elder_user_id, metric_id, metric_value, measured_at, source, entered_by, is_abnormal) VALUES
(1,  3, 1, 128.00, '2026-12-20 08:00:00', 'ELDER',  3, 0),
(2,  3, 1, 135.00, '2026-12-21 08:00:00', 'FAMILY', 5, 0),
(3,  3, 1, 140.00, '2026-12-22 08:00:00', 'DOCTOR', 1, 0),
(4,  3, 1, 141.00, '2026-12-23 08:00:00', 'ELDER',  3, 1),
(5,  3, 1,  85.00, '2026-12-24 08:00:00', 'FAMILY', 5, 1),
(6,  3, 1, 132.00, '2026-12-25 08:00:00', 'DOCTOR', 1, 0),
(7,  3, 3,   6.20, '2026-12-22 07:30:00', 'ELDER',  3, 0),
(8,  3, 3,   7.60, '2026-12-23 07:30:00', 'FAMILY', 5, 1),
(9,  3, 2,  82.00, '2026-12-23 08:00:00', 'ELDER',  3, 0),
(10, 3, 4,  76.00, '2026-12-24 09:00:00', 'DEVICE', 3, NULL),
(11, 4, 1, 138.00, '2026-12-22 08:30:00', 'ELDER',  4, 0),
(12, 4, 1, 150.00, '2026-12-23 08:30:00', 'DOCTOR', 2, 1),
(13, 4, 3,   5.80, '2026-12-24 07:30:00', 'DOCTOR', 2, NULL);

-- 两项血压属于同次自测，只有收缩压配置了阈值。
UPDATE health_record SET batch_id = '00000000-0000-4000-8000-000000000001' WHERE record_id IN (4, 9);
UPDATE health_record SET is_abnormal = NULL WHERE record_id = 9;

-- ------------------------------------------------------------
-- 8. 预警记录（与上面 is_abnormal=1 的记录一一对应）
-- ------------------------------------------------------------
INSERT INTO alert_record
(alert_id, record_id, elder_user_id, metric_id, metric_value, alert_type, status, handled_by, handled_at) VALUES
(1, 4,  3, 1, 141.00, 'ABOVE_UPPER', 'PENDING', NULL, NULL),
(2, 5,  3, 1,  85.00, 'BELOW_LOWER', 'HANDLED', 1, '2026-12-24 10:00:00'),
(3, 8,  3, 3,   7.60, 'ABOVE_UPPER', 'PENDING', NULL, NULL),
(4, 12, 4, 1, 150.00, 'ABOVE_UPPER', 'PENDING', NULL, NULL);

-- ------------------------------------------------------------
-- 9. 沟通消息（仅使用可跨机复现的文本，图片和语音通过页面实际上传）
-- ------------------------------------------------------------
INSERT INTO chat_message
(message_id, elder_user_id, sender_id, receiver_id, content_type, content, attachment_url, is_read) VALUES
(1, 3, 3, 1, 'TEXT',  '张医生，我这两天血压有点高。', NULL, 1),
(2, 3, 1, 3, 'TEXT',  '我看到了，先按时测量，注意休息。', NULL, 1),
(3, 3, 5, 1, 'TEXT', '张医生，王建国今天的测量记录已经录好了，您能看到吗？', NULL, 1),
(4, 3, 1, 5, 'TEXT', '看到了，谢谢。您可以在趋势分析里查看这周的记录。', NULL, 0),
(5, 4, 4, 2, 'TEXT',  '李医生，今天的测量结果已经上传。', NULL, 0);

-- ------------------------------------------------------------
-- 10. 健康建议报告（一份已发送给家属，一份草稿）
-- ------------------------------------------------------------
INSERT INTO health_report
(report_id, elder_user_id, doctor_user_id, period_start, period_end, summary, suggestion, receiver_id, status, created_at, sent_at) VALUES
(1, 3, 1, '2026-12-20', '2026-12-25',
 '本时段收缩压共 6 条记录，均值 126.83 mmHg，最高 141 mmHg，最低 85 mmHg，预警 2 次。',
 '建议保持低盐饮食，按医嘱服药，每天固定时间测量血压，出现头晕及时联系家庭医生。',
 5, 'SENT', '2026-12-26 08:50:00', '2026-12-26 09:00:00'),
(2, 4, 2, '2026-12-22', '2026-12-24',
 '本时段收缩压共 2 条记录，均值 144.00 mmHg，预警 1 次。',
 '草稿，待医生确认后发送。',
 NULL, 'DRAFT', '2026-12-25 09:00:00', NULL);

-- ------------------------------------------------------------
-- 11. 公告
-- ------------------------------------------------------------
INSERT INTO announcement (announcement_id, title, content, publisher_id, status) VALUES
(1, '冬季血压管理小知识', '冬季气温低，血管收缩，血压容易波动。建议老人注意保暖，定时测量，按时服药。', 6, 'PUBLISHED'),
(2, '系统维护通知（已撤下）', '原定维护时间调整，本文已撤下。', 6, 'WITHDRAWN');

-- ------------------------------------------------------------
-- 12. 站内通知
-- ------------------------------------------------------------
INSERT INTO notification (notification_id, user_id, title, content, biz_type, biz_id, is_read) VALUES
(1, 1, '新的异常预警', '王建国 2026-12-23 收缩压 141 mmHg，超出上限。', 'ALERT', 1, 0),
(2, 5, '健康建议报告已送达', '张伟医生发来王建国的健康建议报告。', 'REPORT', 1, 0),
(3, 3, '新公告', '冬季血压管理小知识已发布。', 'ANNOUNCEMENT', 1, 1),
(4, 2, '新的异常预警', '赵秀兰 2026-12-23 收缩压 150 mmHg，超出上限。', 'ALERT', 4, 0);

COMMIT;
