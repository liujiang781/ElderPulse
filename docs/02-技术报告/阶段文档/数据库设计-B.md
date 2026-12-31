# 颐脉 ElderPulse｜数据库设计说明（B）

本文档记录 B 的关系模型、建表、样例与 F07 统计 SQL。A 负责接口、数据访问和事务接入。

配套文件：

- `docs/02-技术报告/figures/图3-1_数据库ER图.png`：数据库 E-R 图
- `docs/02-技术报告/figures/图2-2_分析类图.png`：分析类图，12 个实体类与 12 张表一一对应
- `sql/schema.sql`：建库建表脚本
- `sql/seed.sql`：样例数据脚本
- `sql/statistics.sql`：趋势和汇总查询
- `tests/database-check.sql`：固定样本核对
- `docs/02-技术报告/《社区智慧养老健康监测平台》需求规格说明书.docx`：表2-9 列出分析类的成员与职责

## 1. 数据库与约定

数据库名是 `elder_pulse`。数据库用 MySQL 8。字符集用 `utf8mb4`，排序规则用 `utf8mb4_unicode_ci`。所有表用 InnoDB 引擎。

命名规则如下。表名用小写英文加下划线。主键统一命名为 `表名缩写_id`。外键列用 `xxx_user_id` 或 `xxx_id`。时间列用 `created_at`、`updated_at`、`measured_at` 这类名字。

单位由 `metric_dict` 定义。后端根据指标校验单位，并按同一单位写入 `health_record`。本期数据库中的业务时间以北京时间存为 DATETIME，接口接收带偏移量的 ISO 8601 时间并先换算。数据库连接会话时区应设为 `+08:00`，供默认时间字段使用。

状态字段用 `TINYINT` 或 `ENUM`。关系解除不删除行，只把 `status` 改为 0。这样能验证"解除关系后访问失效"，也保留历史痕迹。

密码字段存 BCrypt 加盐哈希。样例账号的密码是 `ElderPulse@2026`，仅用于课程演示。样例里的姓名、手机号、身份证号、健康数据全部是虚构值。

## 2. E-R 图

![图3-6 数据库物理 E-R 图](../figures/图3-1_数据库ER图.png)

图3-6　数据库物理 E-R 图

图 3-6 按现有 DDL 绘制，列出 12 张表、主键、24 条外键和关键约束。家庭绑定和医患分配各使用一张关联表。老人账号至多对应一份健康档案，一条测量至多对应一条预警。图中同时标注了测量批次、聊天关联老人和草稿收件人约束。

## 3. 关系模式

下面用中文写关系模式。括号里是属性。每个关系都标出主键、候选键和外键。表名用英文标注。

**用户**（`sys_user`）
属性：用户ID，用户名，密码哈希，实名姓名，角色，手机号，身份证号，状态，创建时间，更新时间。
主键：用户ID。候选键：用户名。

**家庭绑定**（`family_binding`）
属性：绑定ID，家属用户ID，老人用户ID，状态，创建时间。
主键：绑定ID。候选键：（家属用户ID，老人用户ID）。
外键：家属用户ID → 用户.用户ID；老人用户ID → 用户.用户ID。

**医患分配**（`doctor_elder`）
属性：分配ID，医生用户ID，老人用户ID，状态，创建时间。
主键：分配ID。候选键：（医生用户ID，老人用户ID）。
外键：医生用户ID → 用户.用户ID；老人用户ID → 用户.用户ID。

**老人健康档案**（`elder_profile`）
属性：档案ID，老人用户ID，病史，过敏史，血型，身高，最近维护人，创建时间，更新时间。
主键：档案ID。候选键：老人用户ID。
外键：老人用户ID → 用户.用户ID；最近维护人 → 用户.用户ID。

**指标字典**（`metric_dict`）
属性：指标ID，指标编码，指标名称，单位，合法输入下限，合法输入上限，状态。
主键：指标ID。候选键：指标编码。

**健康数据记录**（`health_record`）
属性：记录ID，老人用户ID，指标ID，指标值，测量时间，测量批次，来源，录入人，是否异常，创建时间，作废时间，作废医生，作废原因。
主键：记录ID。
外键：老人用户ID → 用户.用户ID；指标ID → 指标字典.指标ID；录入人 → 用户.用户ID。

**阈值配置**（`threshold_config`）
属性：配置ID，老人用户ID，指标ID，下限，上限，设置人，创建时间，更新时间。
主键：配置ID。候选键：（老人用户ID，指标ID）。
外键：老人用户ID → 用户.用户ID；指标ID → 指标字典.指标ID；设置人 → 用户.用户ID。
约束：下限 ≤ 上限。下限与上限允许相等。

**预警记录**（`alert_record`）
属性：预警ID，记录ID，老人用户ID，指标ID，指标值，异常类型，处理状态，处理人，创建时间，处理时间。
主键：预警ID。候选键：记录ID。
外键：记录ID → 健康数据记录.记录ID；老人用户ID → 用户.用户ID；指标ID → 指标字典.指标ID；处理人 → 用户.用户ID。

**消息**（`chat_message`）
属性：消息ID，关联老人，发送人，接收人，消息类型，文字内容，附件引用，是否已读，创建时间。
主键：消息ID。
外键包括关联老人、发送人、接收人，均指向用户主键。

**健康建议报告**（`health_report`）
属性：报告ID，老人用户ID，医生用户ID，统计起始日期，统计结束日期，摘要，建议，收件人，状态，创建时间，发送时间。
主键：报告ID。
外键：老人用户ID → 用户.用户ID；医生用户ID → 用户.用户ID；收件人 → 用户.用户ID。
约束：统计起始日期 ≤ 统计结束日期。

**公告**（`announcement`）
属性：公告ID，标题，正文，发布人，状态，创建时间，更新时间。
主键：公告ID。
外键：发布人 → 用户.用户ID。

**站内通知**（`notification`）
属性：通知ID，接收用户ID，标题，内容，业务类型，业务对象ID，是否已读，创建时间。
主键：通知ID。
外键：接收用户ID → 用户.用户ID。

仅当前负责医生可作废误填的单项测量。系统保留原值、作废时间、医生和原因。作废记录退出明细、趋势、重复判定和新报告统计，关联预警及其通知不再显示。医生可按原测量时间补录，已发报告保持原样。

核心实体按职责拆表。`health_record.is_abnormal` 保存提交时的评估结果，`alert_record` 保存处置状态及触发快照。测量与预警写入应在同一事务中执行，避免评估标记与预警记录不一致。

## 4. 表清单

| 序号 | 表名 | 中文名 | 对应分析类 | 对应功能 | 用途 |
| --- | --- | --- | --- | --- | --- |
| 1 | sys_user | 用户与角色 | 用户 | F01、F02 | 存四类角色的账号与状态 |
| 2 | family_binding | 家庭绑定 | 家庭绑定 | F02 | 存家属与老人的绑定关系 |
| 3 | doctor_elder | 医患分配 | 医患分配 | F02 | 存医生负责老人的关系 |
| 4 | elder_profile | 老人健康档案 | 老人健康档案 | F04 | 存病史、过敏史等基本信息 |
| 5 | metric_dict | 指标字典 | 指标字典 | F05、F06 | 统一指标与单位 |
| 6 | health_record | 健康数据记录 | 健康数据记录 | F05、F07 | 存三方录入的数据 |
| 7 | threshold_config | 阈值配置 | 阈值配置 | F06 | 存指标正常范围 |
| 8 | alert_record | 预警记录 | 预警记录 | F06 | 存异常及处理状态 |
| 9 | chat_message | 沟通消息 | 消息 | F09 | 存文字、图片、语音消息 |
| 10 | health_report | 健康建议报告 | 健康建议报告 | F08 | 存报告与送达状态 |
| 11 | announcement | 公告 | 公告 | F03 | 存健康知识与通知 |
| 12 | notification | 站内通知 | 站内通知 | F06、F08 | 存站内推送 |

## 5. 字段明细

**sys_user**

| 字段 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| user_id | BIGINT UNSIGNED | 主键，自增 | 用户ID |
| username | VARCHAR(50) | 唯一，非空 | 登录账号 |
| password_hash | VARCHAR(100) | 非空 | BCrypt 加盐哈希 |
| real_name | VARCHAR(50) | 非空 | 实名姓名 |
| role | ENUM | 非空 | ADMIN、DOCTOR、ELDER、FAMILY |
| phone | VARCHAR(20) | 可空 | 手机号 |
| id_card_no | VARCHAR(30) | 可空 | 身份证号 |
| status | TINYINT | 默认 1 | 1 启用，0 禁用 |
| created_at / updated_at | DATETIME | 默认当前时间 | 创建与更新时间 |

**family_binding 与 doctor_elder**：两表结构相同，都含自增主键、两个用户ID外键、状态、创建时间。两表都有（两个用户ID）的唯一约束。`status=0` 表示关系已解除。

**elder_profile**：`elder_user_id` 唯一，保证一位老人只有一份档案。`updated_by` 记录最近维护人。

**metric_dict**：`metric_code` 唯一。`input_min` 与 `input_max` 给出合法输入范围，用来拦截非法值。

**health_record** 的 `source` 和 `entered_by` 由服务端确定。`measured_at` 记录测量时刻。本期人工分项录入可将 `batch_id` 留空。该字段预留给同次血压的两条明细，`uk_batch_metric` 保证同一批次内同一指标只出现一次。`is_abnormal` 的 1、0、NULL 分别表示异常、正常、未评估。`idx_elder_metric_time` 支撑按老人、指标及时间检索。

**threshold_config**：`（elder_user_id, metric_id）` 唯一。CHECK 约束 `lower_limit <= upper_limit`。上下限允许相等。

**alert_record**：`record_id` 唯一，保证一条数据记录最多生成一条预警。`alert_type` 取 BELOW_LOWER 或 ABOVE_UPPER。`status` 取 PENDING 或 HANDLED。

**chat_message** 以关联老人及收发双方定位会话上下文。后端从持久化会话关系确定老人，按当前的医患分配和家庭绑定校验双方，再查询历史或下载附件。`attachment_url` 预留受鉴权的附件引用。种子库使用五条文字消息，跨机演示不依赖本地附件。图片和语音通过页面发送，后端保存附件并校验访问者。旧演示库可先备份，在选定演示库后执行 sql/repair-demo-chat.sql。该脚本只匹配固定账号、老人、消息编号、原媒体类型及空内容和空引用，保留已读状态。已有文件引用和新消息不受影响。

**health_report** 的 `period_start` 与 `period_end` 是含两端日期的业务区间。CHECK 约束检查日期顺序及发送必填字段。DRAFT 可暂缺收件人。SENT 必须填写收件人和发送时间，收件人范围由后端在发送时校验。

**announcement**：`status` 取 PUBLISHED 或 WITHDRAWN。撤下不改正文，只改状态。

**notification**：`biz_type` 取 ALERT、REPORT、ANNOUNCEMENT、MESSAGE。`biz_id` 指向对应业务对象。索引 `idx_user_read (user_id, is_read, created_at)` 支撑收件箱查询。

## 6. 视图、存储过程与触发器的取舍

本期不建视图，不写存储过程，不写触发器。原因和替代实现如下。

**视图** 适合固定投影。角色、对象归属和关系状态随请求变化，后端按会话和 `doctor_elder`、`family_binding` 限定查询范围，再由 MyBatis-Plus 执行。

**存储过程**：异常预警、时段统计和报告送达都包含业务判断。放进存储过程会让逻辑分散在数据库和后端两处，调试和单测都变难。替代实现是 Spring Boot 服务层方法，配 JUnit 单元测试。

**触发器**：`is_abnormal` 和 `alert_record` 需要按阈值判断，还要处理"未配置阈值"和"等于边界"等情形。触发器里的判断不容易写单测，也不容易记录失败原因。替代实现是健康数据提交接口在同一事务里完成比较、写 `is_abnormal`、写 `alert_record` 和写 `notification`。

**数据库账号授权**：应用只用一个数据库账号。该账号对 12 张表有 SELECT、INSERT、UPDATE 权限，不给 DROP 和 TRUNCATE。删除需求用 `status` 字段做逻辑失效，不用 DELETE。这样也满足计划里"不得提交真实密钥"的要求。

## 7. 样例数据与验收支撑

样例数据用两位老人、两位医生、一位家属和一位管理员，另加一个已停用账号。测试账号统一密码是 `ElderPulse@2026`。

| user_id | username | 角色 | 说明 |
| --- | --- | --- | --- |
| 1 | doc_zhang | DOCTOR | 张伟，负责王建国 |
| 2 | doc_li | DOCTOR | 李娜，负责赵秀兰；与王建国的关系已解除 |
| 3 | elder_wang | ELDER | 王建国 |
| 4 | elder_zhao | ELDER | 赵秀兰 |
| 5 | family_chen | FAMILY | 陈晓，只绑定王建国；与赵秀兰的绑定已解除 |
| 6 | admin | ADMIN | 管理员 |
| 7 | disabled_demo | FAMILY | 已禁用，用来验证禁用账号无法登录 |

关系表里留了两条 `status=0` 的记录，用来验证"解除关系后访问失效"。`doc_li` 与 `elder_wang` 没有有效分配，用来验证"非负责医生不可查看或修改"。`family_chen` 与 `elder_zhao` 没有有效绑定，用来验证"家属仅看已绑定老人"。

样例数据覆盖计划第 5 节模块测试"健康指标预警"的六种情形。

| 情形 | 样例记录 | 期望结果 |
| --- | --- | --- |
| 非法值 | metric_dict 的 input_min 与 input_max | 提交时拦截并提示 |
| 未配置 | 记录 9（舒张压）、记录 10（心率）、记录 13（血糖） | 不生成预警，按未配置规则处理 |
| 低于下限 | 记录 5，收缩压 85，下限 90 | 生成 BELOW_LOWER 预警 |
| 等于边界 | 记录 3，收缩压 140，上限 140 | 不生成预警 |
| 范围内 | 记录 1、2、6、7、11 | 不生成预警 |
| 高于上限 | 记录 4（141）、记录 8（血糖 7.6）、记录 12（150） | 生成 ABOVE_UPPER 预警 |

记录 3 的收缩压 140 恰好等于上限，记录 4 的 141 是刚越界。两条数据相邻日期，方便对照。

王建国的收缩压有 6 条记录：128、135、140、141、85、132。手算均值是 761 ÷ 6 = 126.83 mmHg。`health_report` 第 1 份报告的摘要里写了这个数值，供 F07 "用固定数据手算核对"使用。

13 条健康数据记录里，ELDER 有 5 条，FAMILY 有 3 条，DOCTOR 有 4 条，DEVICE 有 1 条。前三种是本期要用的三方录入，DEVICE 那条用来验证预留的来源字段。同一位老人按 `measured_at` 排序就能看到三方数据，支撑开工前 30 分钟的场景走查。

## 8. 与接口约定的关系

接口用 `Authorization: Bearer` 携带令牌。单机模式由 Sa-Token 在进程内维护会话，Redis 模式在实例间共享会话。老人编号对应 `sys_user.user_id` 的 ELDER 账号，档案主键为独立的 `profile_id`，操作人由会话得到并映射到 `entered_by`。数据库指标 `SYS_BP`、`DIA_BP`、`GLU`、`HR`、`WEIGHT` 与 A 的预览枚举 `SYSTOLIC`、`DIASTOLIC`、`GLUCOSE`、`HEART_RATE`、`WEIGHT` 对应。正式 API 指标编码以联调确认的契约为准。

A 完成对象鉴权后，用 `statistics.sql` 中的两条预编译查询分别读取趋势和聚合。时间使用 `[start, end)`，趋势以时间和记录 ID 一起排序。聚合使用测量提交时的异常标记，均值保留两位小数，空集返回空趋势、0 条、均值 NULL、0 次异常。含 12 月 20 日至 25 日的查询将结束时间设为 26 日 00:00。

## 9. 运行顺序

在独立空库环境上依次导入 `sql/schema.sql`、`sql/seed.sql`，然后运行 `sql/statistics.sql` 和 `tests/database-check.sql`。导入与查询均使用 UTF-8。初始化脚本面向新库，种子数据作为一个事务导入并使用固定主键。已有演示库应先备份，再由数据负责人决定迁移或使用新的隔离实例。

## 10. Workbench 核对记录

在 MySQL Workbench 8.0 通过本机回环连接 MySQL 8.0.46 的只读样例副本。用 `information_schema` 核对 12 张表、24 条外键。结果网格显示 13 条测量、4 条预警、3 条未评估测量、2 条共用批次号的测量、5 条有关联老人的消息，以及 1 份无收件人的草稿。老人 3 的收缩压在 2026-12-20 至 2026-12-26 的半开区间内有 6 条，均值 126.83 mmHg，异常 2 次。

## 测量作废字段与升级

| 字段 | 含义 | 类型 |
|---|---|---|
| voided_at | 作废时间，空值表示有效 | DATETIME DEFAULT NULL |
| voided_by | 作废医生的用户编号 | BIGINT UNSIGNED DEFAULT NULL |
| void_reason | 作废原因 | VARCHAR(200) DEFAULT NULL |

### 已有数据库升级

新库直接使用本版 schema.sql 和 seed.sql。已有库先备份，在 MySQL 中执行以下检查。

~~~sql
USE elder_pulse;
SHOW COLUMNS FROM health_record LIKE 'void%';
~~~

仅在三列都不存在时执行下列语句一次。三列齐全则跳过，部分存在时先逐列核对结构。已有库不要重跑建表或样例脚本。

~~~sql
USE elder_pulse;
ALTER TABLE health_record
  ADD COLUMN voided_at DATETIME DEFAULT NULL COMMENT '作废时间',
  ADD COLUMN voided_by BIGINT UNSIGNED DEFAULT NULL COMMENT '作废医生',
  ADD COLUMN void_reason VARCHAR(200) DEFAULT NULL COMMENT '作废原因';
~~~

再次检查三列并核对原有记录数，然后重启新版后端，刷新浏览器。旧版后端仍会将作废记录计入统计。
