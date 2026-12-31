# 代码质量、测试覆盖率与静态检查

适用报告第四章第 3 节和第五章。2026-12-29 对应 `e0d8531` 的隔离构建产物，Windows、JDK 17、Maven 3.9.14、独立 MySQL 样例库及 Redis 测试库。以下为留存报告复核，未对 C 新增联系人代码重新执行测试。

## 1. 检查范围和结论

Java 包按业务模块组织，接口请求、数据库实体和对外响应分离。类名用大驼峰，字段及 JSON 属性用小驼峰，表名与列名使用小写下划线。数据库访问通过参数绑定，身份与记录来源由服务端确定。

| 检查 | 执行结果 | 结果边界 |
|---|---|---|
| Maven verify | 30 项通过，失败、错误、跳过均为 0 | 仅计本次 Surefire 用例 |
| PMD 插件 3.26.0 | 初检报告列出 3 项 UnnecessaryImport，清除或改为显式导入后复检 0 项 | 默认规则，涉及消息、健康及账号控制器相关文件 |
| SpotBugs 4.9.3.0 | BugInstance 0，Error 0 | 仅 High 阈值，不代表所有级别均无告警 |
| JaCoCo 0.8.13 | 行 642/742，86.5%；分支 202/296，68.2% | 取 XML 根级计数和 HTML 总计行，不能按类直接相加 |

30 项包括默认配置 1 项、演示 2 项、基础组件 7 项、健康规则 2 项、测量上下文 1 项、MySQL 工作流 14 项、Redis 工作流 2 项、权限规则 1 项。双实例 Node 测试和浏览器操作另计。此前 B 的 27 项对应 `b3de071`。新增的 3 项分别验证错误响应追踪号和请求间清理、多标签页和注销失效、单指标报告及结束日边界。

## 2. 覆盖率截图和读法

![图 A-1 颐脉后端 JaCoCo 总览](../测试证据/A-quality/overview.png)

图 A-1 中第一个 Cov. 为指令覆盖率。行覆盖率根据 Lines 与 Missed 计算，即 (742 − 100) / 742。分支覆盖率根据 296 个分支中未覆盖的 94 个计算。嵌套类可能共享源代码行，因此按 CSV 类行求和与按源文件统计可能相差一行。

![图 A-2 健康服务实现包 JaCoCo 明细](../测试证据/A-quality/health.png)

| 源文件 | 覆盖行/总行 | 行覆盖率 |
|---|---:|---:|
| HealthServiceImpl.java | 94/96 | 97.9% |
| ReportServiceImpl.java | 77/78 | 98.7% |
| RecordContext.java | 5/5 | 100.0% |
| RelationServiceImpl.java | 39/47 | 83.0% |
| MessageServiceImpl.java | 25/26 | 96.2% |
| NotificationSocket.java | 57/66 | 86.4% |
| AccountServiceImpl.java | 15/38 | 39.5% |
| NoticeServiceImpl.java | 8/19 | 42.1% |
| RedisRelay.java | 14/36 | 38.9% |

指导书第 4 章 3.2 要求核心模块行覆盖率至少 50%。健康、报告、关系及消息服务已达到该水平。若单独按源文件考核，账号、公告和 Redis 转发仍低于 50%。建议补账号创建与停用、公告编辑与撤下、跨节点转发与异常消息的自动化测试。双实例测试使用独立进程，其执行数据未计入本次 JaCoCo。

## 3. 可复核证据

| 场景 | 检查方法与观察 |
|---|---|
| 越权及隐私 | 管理员能查老人目录和关系，读取健康档案返回 403。用户列表响应不含密码哈希。家属解绑后原令牌不能读取原档案。 |
| 事务回滚 | 通知写入后模拟异常，测量、预警和通知三表计数不变。 |
| 去重边界 | 前后 60 秒包含端点，61 秒放行。冲突优先于数值相同。独立路径见 [A 的优化与复测](A-后端优化与复测.md)。 |
| 报告统计 | 老人 3 的 SYS_BP 在 2026-12-20 至 26 日左闭右开区间内为 6 条、126.83 mmHg、异常 2 次。结束日改为 25 日后为 5 条。 |
| 跨实例提醒 | 两个 Java 进程各连接一个家属窗口，医生发送一条消息，两个家属连接各收一次 MESSAGE，无关连接零次。两端日志可检索相同追踪号。 |
| 运维隔离 | 两个管理端口 health 均为 UP，管理端口 env 与业务端口 actuator/health 均为 404。 |

历史 50/100 并发写入及 100 账号结果沿用原报告的版本和环境。本轮未复测新增报告聚合的吞吐量，不能把旧版测量接口的提升归因于新报告查询。

## 4. 复现

按[部署说明](A-系统部署与运行说明.md)准备专用样例 MySQL 和独立 Redis。开放测试开关后运行以下命令。如果有用例跳过，应先检查环境变量，不能仅凭 BUILD SUCCESS 判定集成测试通过。

```powershell
$env:ELDERPULSE_TEST_MYSQL = "true"
$env:ELDERPULSE_TEST_REDIS = "true"
try { mvn -f backend/pom.xml -Pquality verify }
finally { Remove-Item Env:ELDERPULSE_TEST_MYSQL, Env:ELDERPULSE_TEST_REDIS }
```

常规输出位于 backend/target 下的 surefire-reports、site/jacoco、pmd.xml 和 spotbugsXml.xml。双实例复测按[后端接入说明](../../01-软件系统/后端接入说明.md)运行 tests/redis-relay.mjs。
