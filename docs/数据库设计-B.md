# 颐脉 ElderPulse｜数据库设计说明（B）

本文档是 B 在 D1 下午 T2 的交付物。依据《三人四天分工与验收计划》第 3 节排期和第 4 章技术报告分工，B 负责分析类图、E-R 图、关系模式、建表和样例 SQL，并维护数据库、样例数据和按时段统计的查询接口。

配套文件：

- `docs/figures/图3-1_数据库ER图.png`：数据库 E-R 图
- `docs/figures/图2-2_分析类图.png`：分析类图，12 个实体类与 12 张表一一对应
- `sql/schema.sql`：建库建表脚本
- `sql/seed.sql`：样例数据脚本
- `docs/《社区智慧养老健康监测平台》需求规格说明书.docx`：表2-9 列出分析类的成员与职责

## 1. 数据库与约定

数据库名是 `elder_pulse`。数据库用 MySQL 8。字符集用 `utf8mb4`，排序规则用 `utf8mb4_unicode_ci`。所有表用 InnoDB 引擎。

命名规则如下。表名用小写英文加下划线。主键统一命名为 `表名缩写_id`。外键列用 `xxx_user_id` 或 `xxx_id`。时间列用 `created_at`、`updated_at`、`measured_at` 这类名字。

单位只在 `metric_dict` 里定义。`health_record` 只存数值和 `metric_id`。这样三方录入的数据单位统一，也方便按指标统计。

状态字段用 `TINYINT` 或 `ENUM`。关系解除不删除行，只把 `status` 改为 0。这样能验证"解除关系后访问失效"，也保留历史痕迹。

密码字段存 BCrypt 加盐哈希。样例账号的密码是 `ElderPulse@2026`，仅用于课程演示。样例里的姓名、手机号、身份证号、健康数据全部是虚构值。

## 2. E-R 图

![图3-1 数据库E-R图](figures/图3-1_数据库ER图.png)

图3-1　数据库 E-R 图

图中画了 10 个主要实体和 12 个联系。用户是中心实体。家庭绑定和医患负责都是用户与用户之间的多对多联系，在关系模式里各自落成一张关联表。老人健康档案与用户是一对一。健康数据记录与用户是一对多，与指标字典是多对一。阈值配置与指标字典是多对一。健康数据记录触发预警记录。用户生成并送达健康建议报告，用户收到站内通知，管理员发布公告，用户之间收发消息。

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
属性：记录ID，老人用户ID，指标ID，指标值，测量时间，来源，录入人，是否异常，创建时间。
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
属性：消息ID，发送人，接收人，消息类型，文字内容，附件地址，是否已读，创建时间。
主键：消息ID。
外键：发送人 → 用户.用户ID；接收人 → 用户.用户ID。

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

12 个关系都是第三范式。非主属性完全依赖主键，没有传递依赖。`health_record` 的 `is_abnormal` 是冗余字段，用来在列表页快速筛出异常数据。它由后端在提交时写入，并与 `alert_record` 保持一致。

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

**health_record**：`source` 取 ELDER、FAMILY、DOCTOR、DEVICE 四种值，分别对应老人自录、家属代录、医生补录、设备接入（预留）。`entered_by` 单独存录入人。`measured_at` 存测量时间，与 `created_at` 分开。联合索引 `idx_elder_metric_time (elder_user_id, metric_id, measured_at)` 支撑按时段统计。

**threshold_config**：`（elder_user_id, metric_id）` 唯一。CHECK 约束 `lower_limit <= upper_limit`。上下限允许相等。

**alert_record**：`record_id` 唯一，保证一条数据记录最多生成一条预警。`alert_type` 取 BELOW_LOWER 或 ABOVE_UPPER。`status` 取 PENDING 或 HANDLED。

**chat_message**：`content_type` 取 TEXT、IMAGE、VOICE。`attachment_url` 存附件地址。索引 `idx_pair_time (sender_id, receiver_id, created_at)` 支撑历史记录查询。会话权限不在表里冗余存放，由后端按 `doctor_elder` 和 `family_binding` 校验。

**health_report**：`period_start` 与 `period_end` 是 DATE 类型。CHECK 约束保证起始日期不晚于结束日期。`status` 取 DRAFT 或 SENT。`receiver_id` 指定收件人。

**announcement**：`status` 取 PUBLISHED 或 WITHDRAWN。撤下不改正文，只改状态。

**notification**：`biz_type` 取 ALERT、REPORT、ANNOUNCEMENT、MESSAGE。`biz_id` 指向对应业务对象。索引 `idx_user_read (user_id, is_read, created_at)` 支撑收件箱查询。

## 6. 视图、存储过程与触发器的取舍

本期不建视图，不写存储过程，不写触发器。原因和替代实现如下。

**视图**：系统按对象鉴权，同一张表对不同角色返回的行不同。视图无法带上 JWT 里的用户身份，也挡不住越权读取。替代实现是后端在 /api 接口里按 `doctor_elder` 和 `family_binding` 拼查询条件，再由 MyBatis-Plus 执行。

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

后端接口统一加 /api 前缀，用 JWT 做身份认证。B 另外负责按时段统计的查询接口，入参是老人编号、指标和起止日期，出参是趋势序列、均值和异常次数。该接口直接查 `health_record` 的 `idx_elder_metric_time` 索引和 `alert_record` 的 `idx_elder_status` 索引。接口定稿由 A、B、C 在 T2 交接时完成。

## 9. 运行顺序

先执行 `sql/schema.sql`，再执行 `sql/seed.sql`。两个脚本都是 MySQL 8 语法。脚本用 `CREATE DATABASE IF NOT EXISTS` 和显式 `user_id`，重复执行 `schema.sql` 前需要先删库或清表。演示环境重建时按这个顺序执行。
