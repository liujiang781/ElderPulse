-- ============================================================
-- 颐脉 ElderPulse｜数据库建表脚本
-- 数据库：elder_pulse   MySQL 8   字符集：utf8mb4   引擎：InnoDB
-- 负责人：B（需求分析、数据库与测试）
-- 说明：本脚本只建库建表，不含真实个人健康数据。样例数据见 seed.sql。
-- ============================================================

CREATE DATABASE IF NOT EXISTS elder_pulse
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_unicode_ci;

USE elder_pulse;

-- ------------------------------------------------------------
-- 1. sys_user 用户与角色（F01）
-- ------------------------------------------------------------
CREATE TABLE sys_user (
  user_id       BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '用户ID',
  username      VARCHAR(50)  NOT NULL COMMENT '登录账号',
  password_hash VARCHAR(100) NOT NULL COMMENT '密码加盐哈希（BCrypt）',
  real_name     VARCHAR(50)  NOT NULL COMMENT '实名姓名',
  role          ENUM('ADMIN','DOCTOR','ELDER','FAMILY') NOT NULL COMMENT '角色',
  phone         VARCHAR(20)  DEFAULT NULL COMMENT '手机号',
  id_card_no    VARCHAR(30)  DEFAULT NULL COMMENT '身份证号',
  status        TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1启用，0禁用',
  created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (user_id),
  UNIQUE KEY uk_username (username),
  KEY idx_role_status (role, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户与角色';

-- ------------------------------------------------------------
-- 2. family_binding 家庭绑定（F02）
-- ------------------------------------------------------------
CREATE TABLE family_binding (
  binding_id     BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '绑定ID',
  family_user_id BIGINT UNSIGNED NOT NULL COMMENT '家属用户ID',
  elder_user_id  BIGINT UNSIGNED NOT NULL COMMENT '老人用户ID',
  status         TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1有效，0已解除',
  created_at     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (binding_id),
  UNIQUE KEY uk_family_elder (family_user_id, elder_user_id),
  KEY idx_elder (elder_user_id),
  CONSTRAINT fk_binding_family FOREIGN KEY (family_user_id) REFERENCES sys_user (user_id),
  CONSTRAINT fk_binding_elder  FOREIGN KEY (elder_user_id)  REFERENCES sys_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='家属与老人的绑定关系';

-- ------------------------------------------------------------
-- 3. doctor_elder 医患分配（F02）
-- ------------------------------------------------------------
CREATE TABLE doctor_elder (
  assignment_id  BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '分配ID',
  doctor_user_id BIGINT UNSIGNED NOT NULL COMMENT '家庭医生用户ID',
  elder_user_id  BIGINT UNSIGNED NOT NULL COMMENT '老人用户ID',
  status         TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1有效，0已解除',
  created_at     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (assignment_id),
  UNIQUE KEY uk_doctor_elder (doctor_user_id, elder_user_id),
  KEY idx_elder (elder_user_id),
  CONSTRAINT fk_assign_doctor FOREIGN KEY (doctor_user_id) REFERENCES sys_user (user_id),
  CONSTRAINT fk_assign_elder  FOREIGN KEY (elder_user_id)  REFERENCES sys_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='医生负责老人的分配关系';

-- ------------------------------------------------------------
-- 4. elder_profile 老人健康档案（F04）
-- ------------------------------------------------------------
CREATE TABLE elder_profile (
  profile_id     BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '档案ID',
  elder_user_id  BIGINT UNSIGNED NOT NULL COMMENT '老人用户ID',
  medical_history VARCHAR(500) DEFAULT NULL COMMENT '病史',
  allergy_history VARCHAR(500) DEFAULT NULL COMMENT '过敏史',
  blood_type     VARCHAR(10)  DEFAULT NULL COMMENT '血型',
  height_cm      DECIMAL(5,1) DEFAULT NULL COMMENT '身高（cm）',
  updated_by     BIGINT UNSIGNED DEFAULT NULL COMMENT '最近维护人',
  created_at     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (profile_id),
  UNIQUE KEY uk_elder (elder_user_id),
  CONSTRAINT fk_profile_elder FOREIGN KEY (elder_user_id) REFERENCES sys_user (user_id),
  CONSTRAINT fk_profile_updater FOREIGN KEY (updated_by) REFERENCES sys_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='老人基本健康档案';

-- ------------------------------------------------------------
-- 5. metric_dict 指标字典（F05、F06）
-- 单位只在字典中定义，记录表只存数值，保证统一单位。
-- ------------------------------------------------------------
CREATE TABLE metric_dict (
  metric_id   BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '指标ID',
  metric_code VARCHAR(30) NOT NULL COMMENT '指标编码',
  metric_name VARCHAR(50) NOT NULL COMMENT '指标名称',
  unit        VARCHAR(20) NOT NULL COMMENT '单位',
  input_min   DECIMAL(10,2) DEFAULT NULL COMMENT '合法输入下限',
  input_max   DECIMAL(10,2) DEFAULT NULL COMMENT '合法输入上限',
  status      TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1启用，0停用',
  PRIMARY KEY (metric_id),
  UNIQUE KEY uk_metric_code (metric_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='健康指标与单位字典';

-- ------------------------------------------------------------
-- 6. health_record 健康数据记录（F05、F07）
-- 来源与录入人分开保存：老人自录、家属代录、医生补录、设备接入（预留）。
-- ------------------------------------------------------------
CREATE TABLE health_record (
  record_id     BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '记录ID',
  elder_user_id BIGINT UNSIGNED NOT NULL COMMENT '老人用户ID',
  metric_id     BIGINT UNSIGNED NOT NULL COMMENT '指标ID',
  metric_value  DECIMAL(10,2) NOT NULL COMMENT '指标值（单位见指标字典）',
  measured_at   DATETIME NOT NULL COMMENT '测量时间',
  batch_id      CHAR(36) CHARACTER SET ascii COLLATE ascii_bin DEFAULT NULL COMMENT '服务端生成的测量批次号',
  source        ENUM('ELDER','FAMILY','DOCTOR','DEVICE') NOT NULL COMMENT '来源',
  entered_by    BIGINT UNSIGNED NOT NULL COMMENT '录入人用户ID',
  is_abnormal   TINYINT DEFAULT NULL COMMENT '1异常，0正常，NULL未评估',
  created_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  voided_at DATETIME DEFAULT NULL COMMENT '作废时间',
  voided_by BIGINT UNSIGNED DEFAULT NULL COMMENT '作废医生',
  void_reason VARCHAR(200) DEFAULT NULL COMMENT '作废原因',
  PRIMARY KEY (record_id),
  UNIQUE KEY uk_batch_metric (batch_id, metric_id),
  KEY idx_elder_metric_time (elder_user_id, metric_id, measured_at),
  KEY idx_measured_at (measured_at),
  CONSTRAINT fk_record_elder  FOREIGN KEY (elder_user_id) REFERENCES sys_user (user_id),
  CONSTRAINT fk_record_metric FOREIGN KEY (metric_id)     REFERENCES metric_dict (metric_id),
  CONSTRAINT fk_record_enter  FOREIGN KEY (entered_by)    REFERENCES sys_user (user_id),
  CONSTRAINT chk_record_abnormal CHECK (is_abnormal IN (0, 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='多源健康数据记录';

-- ------------------------------------------------------------
-- 7. threshold_config 阈值配置（F06）
-- lower_limit 与 upper_limit 允许相等，用于验证边界情形。
-- ------------------------------------------------------------
CREATE TABLE threshold_config (
  config_id     BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '配置ID',
  elder_user_id BIGINT UNSIGNED NOT NULL COMMENT '老人用户ID',
  metric_id     BIGINT UNSIGNED NOT NULL COMMENT '指标ID',
  lower_limit   DECIMAL(10,2) NOT NULL COMMENT '下限',
  upper_limit   DECIMAL(10,2) NOT NULL COMMENT '上限',
  set_by        BIGINT UNSIGNED NOT NULL COMMENT '设置人（家庭医生）',
  created_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (config_id),
  UNIQUE KEY uk_elder_metric (elder_user_id, metric_id),
  CONSTRAINT fk_threshold_elder  FOREIGN KEY (elder_user_id) REFERENCES sys_user (user_id),
  CONSTRAINT fk_threshold_metric FOREIGN KEY (metric_id)     REFERENCES metric_dict (metric_id),
  CONSTRAINT fk_threshold_setter FOREIGN KEY (set_by)        REFERENCES sys_user (user_id),
  CONSTRAINT chk_limit_order CHECK (lower_limit <= upper_limit)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='健康指标阈值配置';

-- ------------------------------------------------------------
-- 8. alert_record 预警记录（F06）
-- ------------------------------------------------------------
CREATE TABLE alert_record (
  alert_id      BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '预警ID',
  record_id     BIGINT UNSIGNED NOT NULL COMMENT '触发的数据记录ID',
  elder_user_id BIGINT UNSIGNED NOT NULL COMMENT '老人用户ID',
  metric_id     BIGINT UNSIGNED NOT NULL COMMENT '指标ID',
  metric_value  DECIMAL(10,2) NOT NULL COMMENT '触发时的指标值',
  alert_type    ENUM('BELOW_LOWER','ABOVE_UPPER') NOT NULL COMMENT '异常类型',
  status        ENUM('PENDING','HANDLED') NOT NULL DEFAULT 'PENDING' COMMENT '处理状态',
  handled_by    BIGINT UNSIGNED DEFAULT NULL COMMENT '处理人',
  created_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  handled_at    DATETIME DEFAULT NULL COMMENT '处理时间',
  PRIMARY KEY (alert_id),
  UNIQUE KEY uk_record (record_id),
  KEY idx_elder_status (elder_user_id, status),
  CONSTRAINT fk_alert_record FOREIGN KEY (record_id)     REFERENCES health_record (record_id),
  CONSTRAINT fk_alert_elder  FOREIGN KEY (elder_user_id) REFERENCES sys_user (user_id),
  CONSTRAINT fk_alert_metric FOREIGN KEY (metric_id)     REFERENCES metric_dict (metric_id),
  CONSTRAINT fk_alert_handler FOREIGN KEY (handled_by)   REFERENCES sys_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='异常预警记录';

-- ------------------------------------------------------------
-- 9. chat_message 沟通消息（F09）
-- 同一医生与家属可能联系多位老人，消息必须记录所讨论的老人。
-- ------------------------------------------------------------
CREATE TABLE chat_message (
  message_id     BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '消息ID',
  elder_user_id  BIGINT UNSIGNED NOT NULL COMMENT '会话关联的老人用户ID',
  sender_id      BIGINT UNSIGNED NOT NULL COMMENT '发送人用户ID',
  receiver_id    BIGINT UNSIGNED NOT NULL COMMENT '接收人用户ID',
  content_type   ENUM('TEXT','IMAGE','VOICE') NOT NULL DEFAULT 'TEXT' COMMENT '消息类型',
  content        TEXT DEFAULT NULL COMMENT '文字内容',
  attachment_url VARCHAR(255) DEFAULT NULL COMMENT '附件地址',
  is_read        TINYINT NOT NULL DEFAULT 0 COMMENT '是否已读：1是，0否',
  created_at     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (message_id),
  KEY idx_pair_time (elder_user_id, sender_id, receiver_id, created_at, message_id),
  KEY idx_receiver (receiver_id, is_read),
  CONSTRAINT fk_msg_elder    FOREIGN KEY (elder_user_id) REFERENCES sys_user (user_id),
  CONSTRAINT fk_msg_sender   FOREIGN KEY (sender_id)   REFERENCES sys_user (user_id),
  CONSTRAINT fk_msg_receiver FOREIGN KEY (receiver_id) REFERENCES sys_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='医患沟通消息';

-- ------------------------------------------------------------
-- 10. health_report 健康建议报告（F08）
-- ------------------------------------------------------------
CREATE TABLE health_report (
  report_id      BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '报告ID',
  elder_user_id  BIGINT UNSIGNED NOT NULL COMMENT '老人用户ID',
  doctor_user_id BIGINT UNSIGNED NOT NULL COMMENT '生成报告的医生ID',
  period_start   DATE NOT NULL COMMENT '统计起始日期',
  period_end     DATE NOT NULL COMMENT '统计结束日期',
  summary        VARCHAR(1000) DEFAULT NULL COMMENT '时段摘要',
  suggestion     VARCHAR(2000) DEFAULT NULL COMMENT '健康建议',
  receiver_id    BIGINT UNSIGNED DEFAULT NULL COMMENT '收件人（老人或有效绑定家属），草稿可暂缺',
  status         ENUM('DRAFT','SENT') NOT NULL DEFAULT 'DRAFT' COMMENT '状态',
  created_at     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  sent_at        DATETIME DEFAULT NULL COMMENT '发送时间',
  PRIMARY KEY (report_id),
  KEY idx_elder_period (elder_user_id, period_start, period_end),
  KEY idx_receiver (receiver_id),
  CONSTRAINT fk_report_elder    FOREIGN KEY (elder_user_id)  REFERENCES sys_user (user_id),
  CONSTRAINT fk_report_doctor   FOREIGN KEY (doctor_user_id) REFERENCES sys_user (user_id),
  CONSTRAINT fk_report_receiver FOREIGN KEY (receiver_id)    REFERENCES sys_user (user_id),
  CONSTRAINT chk_period CHECK (period_start <= period_end),
  CONSTRAINT chk_report_send CHECK (
    (status = 'DRAFT' AND sent_at IS NULL)
    OR (status = 'SENT' AND receiver_id IS NOT NULL AND sent_at IS NOT NULL)
  )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='健康建议报告';

-- ------------------------------------------------------------
-- 11. announcement 公告（F03）
-- ------------------------------------------------------------
CREATE TABLE announcement (
  announcement_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '公告ID',
  title           VARCHAR(100) NOT NULL COMMENT '标题',
  content         TEXT NOT NULL COMMENT '正文',
  publisher_id    BIGINT UNSIGNED NOT NULL COMMENT '发布人（管理员）',
  status          ENUM('PUBLISHED','WITHDRAWN') NOT NULL DEFAULT 'PUBLISHED' COMMENT '状态',
  created_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (announcement_id),
  KEY idx_status_time (status, created_at),
  CONSTRAINT fk_announce_publisher FOREIGN KEY (publisher_id) REFERENCES sys_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='健康知识与通知公告';

-- ------------------------------------------------------------
-- 12. notification 站内通知（F06、F08）
-- ------------------------------------------------------------
CREATE TABLE notification (
  notification_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '通知ID',
  user_id         BIGINT UNSIGNED NOT NULL COMMENT '接收用户ID',
  title           VARCHAR(100) NOT NULL COMMENT '标题',
  content         VARCHAR(500) DEFAULT NULL COMMENT '内容',
  biz_type        ENUM('ALERT','REPORT','ANNOUNCEMENT','MESSAGE') NOT NULL COMMENT '业务类型',
  biz_id          BIGINT UNSIGNED DEFAULT NULL COMMENT '业务对象ID',
  is_read         TINYINT NOT NULL DEFAULT 0 COMMENT '是否已读：1是，0否',
  created_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (notification_id),
  KEY idx_user_read (user_id, is_read, created_at),
  CONSTRAINT fk_notify_user FOREIGN KEY (user_id) REFERENCES sys_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='站内通知';
