# 颐脉 ElderPulse 后端核心技术与实现

适用版本为 feature/system 的 `e0d8531`，对应技术报告第四章第 2 节。以下代码摘自该版本，完整上下文见各节源码链接。

## 一、功能与访问边界

| 业务 | 实现入口 | 服务端承担的判断 |
|---|---|---|
| F01 登录与账号 | AccountServiceImpl、WebConfig | 校验密码、账号状态和登录会话。管理员不能停用自己。 |
| F02 人员关系 | RelationServiceImpl、AccessGuard | 按老人管理家庭绑定与负责医生。管理员可以选择老人管理关系，不能直接读取健康档案。 |
| F03 社区公告 | NoticeServiceImpl | 管理员发布、编辑、撤下，用户读取有效公告。 |
| F04 健康档案 | HealthServiceImpl | 本人和绑定家属可读，负责医生可维护。 |
| F05–F07 测量、预警与趋势 | HealthServiceImpl、RecordContext | 根据登录角色确定来源，校验单位、范围、重复提交及个人阈值。 |
| F08 健康建议报告 | ReportServiceImpl | 草稿仅当前负责的原作者可维护，发送时重验关系和指定收件人。 |
| F09 消息及附件 | MessageServiceImpl、AttachmentStore、Inbox | 双方均需对指定老人有权限，其中一方为负责医生。消息、附件按老人和双方账号隔离。 |

入口拦截器核验登录及账号状态，[AccessGuard](../../../backend/src/main/java/cn/elderpulse/security/AccessGuard.java) 再判断操作者与目标老人的关系。角色能决定允许执行哪些操作，绑定关系决定这些操作可以作用于哪位老人。家属解绑后即使令牌未过期，下一次读取原会话也会返回 403。

## 二、不同来源提交相近测量时如何处理

同一老人可能先自行测量，再由家属代录。服务将时间换算至上海时区并保留到秒，在事务中先锁定老人记录，再核验关系。绑定、解绑和改派采用相同的老人行锁。查询在前后 60 秒闭区间内读取同一指标的极值，同时取得字典和个人阈值。

```java
// RecordContext.match，窗口内所有值都与输入相同，才属于疑似重复。
if (minValue == null) return Match.NEW;
return minValue.compareTo(value) == 0 && maxValue.compareTo(value) == 0
        ? Match.POSSIBLE_DUPLICATE : Match.CONFLICT;
```

例如输入 141，窗口内有 141.00 时提示疑似重复，有 140 和 141 时优先提示冲突。两种情况首次均返回 409。明确确认后保留原记录并新增一条，不能把这一规则当作网络重试的通用幂等保证。

无个人阈值时，异常标记保留 NULL，计入统计均值但不增加异常次数。等于上下限视为正常。越界时，测量、预警和站内通知同一事务提交，医生处理预警时用包含所属老人和 PENDING 状态的条件更新，避免重复处置。见 [HealthServiceImpl](../../../backend/src/main/java/cn/elderpulse/modules/health/service/impl/HealthServiceImpl.java) 和[去重路径图](A-后端优化与复测.md)。

## 三、趋势明细与报告摘要分别查询

趋势图需要每个数据点，报告只需要各指标的统计结果。旧版全指标报告逐项调用趋势服务，新版用一次分组查询获取各指标总和、样本数、异常数和未评估数。以下为[映射文件](../../../backend/src/main/resources/mapper/health/HealthRecordMapper.xml)中的统计表达式。

```sql
count(r.record_id) as samples,
sum(r.metric_value) as total,
count(case when r.is_abnormal=1 then 1 end) as abnormal,
count(r.record_id)-count(r.is_abnormal) as unassessed
```

以启用的指标为主表，按老人及左闭右开时间范围连接记录，避免混合不同单位。没有匹配记录时 COUNT(record_id) 为零，避免把空连接算作一次测量。服务跳过空组，以精确总和除以样本数并按 HALF_UP 保留两位小数。全部分组为空时拒绝发送。该改动减少查询与明细传输，尚未单独量化大样本加速幅度。

[草稿发送](../../../backend/src/main/java/cn/elderpulse/modules/health/service/impl/ReportServiceImpl.java)使用 FOR UPDATE 锁定草稿行，检查状态和收件人后，写入已发报告与站内通知。并发重复发送已发草稿返回 409。已有草稿在事务失败后可重试，直接发送失败不会自动创建草稿。

## 四、联系人与消息交付

聊天正文和附件经 HTTP 鉴权读写。附件先校验大小及文件头，写入临时文件后再移动至 UUID 文件名，失败时清理临时文件。下载重新校验会话授权。样例中的旧附件没有对应文件，演示应上传新附件。

[NotificationSocket](../../../backend/src/main/java/cn/elderpulse/modules/chat/websocket/NotificationSocket.java) 维护账号到会话集合的索引，同时用会话反查登录信息。单次推送只遍历目标用户的连接，再验证令牌。连接关闭时从两个索引移除，定时任务仍每 5 秒检查全体连接。Redis 模式下各实例通过 [RedisRelay](../../../backend/src/main/java/cn/elderpulse/modules/chat/service/RedisRelay.java) 交换通知提示。

C 在 `d19d082` 新增联系人选择及 ContactController，未包含在本节后端基线。合并后应在接口约定中加入 GET /api/elders/{elder}/contacts，核对返回字段 userId、displayName、role，并复测解绑、改派和跨老人隔离。
