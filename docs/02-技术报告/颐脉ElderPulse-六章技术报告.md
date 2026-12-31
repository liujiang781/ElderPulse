**颐脉 ElderPulse**

**基于多源数据融合的社区智慧养老健康监测平台**

**《软件系统开发实践》技术报告**

河北工业大学 · 软件工程

班级　软件242

组长　刘梦阳（245196）

成员　梁雯惠（245195）、程婉芯（244504）

指导教师　吴鸿涛

2026 年 12 月

**目录**

- [第一章 项目开发计划书](#第一章-项目开发计划书)
  - [1 概述](#1-概述)
  - [2 可行性分析](#2-可行性分析)
  - [3 方案选择](#3-方案选择)
  - [4 进度计划](#4-进度计划)
  - [5 人员组织](#5-人员组织)
- [第二章 需求规格说明书](#第二章-需求规格说明书)
  - [1．系统功能需求](#1系统功能需求)
  - [2．系统性能需求](#2系统性能需求)
  - [3．系统界面与接口需求](#3系统界面与接口需求)
  - [4．目标系统假设与约束条件](#4目标系统假设与约束条件)
  - [5．需求核验](#5需求核验)
- [第三章 设计规格说明书](#第三章-设计规格说明书)
  - [后端结构](#后端结构)
  - [模型命名与接口边界](#模型命名与接口边界)
  - [业务调用关系](#业务调用关系)
  - [ADR-03 通知传输](#adr-03-通知传输)
  - [部署与运行](#部署与运行)
  - [架构决策记录](#架构决策记录)
  - [可选 Redis 与数据一致性](#可选-redis-与数据一致性)
  - [建模说明](#建模说明)
  - [设计类和协作](#设计类和协作)
  - [联系人选择与对象权限](#联系人选择与对象权限)
  - [预警状态](#预警状态)
  - [报告发送与一致性](#报告发送与一致性)
  - [本期实现决定](#本期实现决定)
  - [统计查询与数据约束](#统计查询与数据约束)
  - [数据结构设计](#数据结构设计)
  - [物理表字段清单](#物理表字段清单)
- [第四章 系统实现及部署报告](#第四章-系统实现及部署报告)
  - [当前实现与运行记录](#当前实现与运行记录)
  - [核心规则与界面](#核心规则与界面)
  - [四角色桌面操作](#四角色桌面操作)
  - [桌面端的操作与授权](#桌面端的操作与授权)
  - [测量写入与异常恢复](#测量写入与异常恢复)
  - [本地部署与数据复现](#本地部署与数据复现)
  - [版本管理与质量验证](#版本管理与质量验证)
- [第五章 系统测试报告](#第五章-系统测试报告)
  - [1. 策略与复现](#1-策略与复现)
  - [2. 功能测试记录](#2-功能测试记录)
  - [3. 健康指标预警基本路径](#3-健康指标预警基本路径)
  - [4. 性能和安全基础测试](#4-性能和安全基础测试)
  - [5. 缺陷与历史测试基线](#5-缺陷与历史测试基线)
  - [6. 后端缺陷复测（2026-12-28）](#6-后端缺陷复测2026-12-28)
  - [7. A 对照新版用例图补测（2026-12-29）](#7-a-对照新版用例图补测2026-12-29)
  - [8. B 对 main 的独立复测（2026-12-29）](#8-b-对-main-的独立复测2026-12-29)
  - [9. HTTP 性能基线与优化顺序（2026-12-29）](#9-http-性能基线与优化顺序2026-12-29)
  - [10. B 独立回归与白盒测试（b3de071）](#10-b-独立回归与白盒测试b3de071)
  - [11. B 的性能与并发复测（b3de071）](#11-b-的性能与并发复测b3de071)
  - [12. 四角色桌面联调与缺陷复核](#12-四角色桌面联调与缺陷复核)
  - [13. b313aa4 复测与安全证据](#13-b313aa4-复测与安全证据)
  - [14. b313aa4 压力与数据库一致性](#14-b313aa4-压力与数据库一致性)
  - [15. 联系人、桌面交互与分支差异](#15-联系人桌面交互与分支差异)
  - [16. b313aa4 阶段结论与验收](#16-b313aa4-阶段结论与验收)
  - [17. 合并版回归与联系人权限](#17-合并版回归与联系人权限)
  - [18. 桌面、构建与压力复验](#18-桌面构建与压力复验)
  - [19. 成果包复验与结果](#19-成果包复验与结果)
- [第六章 项目总结与团队协作报告](#第六章-项目总结与团队协作报告)
  - [成果与目标完成情况](#成果与目标完成情况)
  - [阶段协作](#阶段协作)
  - [协作与改进](#协作与改进)
  - [参考材料](#参考材料)

# 第一章 项目开发计划书

河北工业大学《软件系统开发实践》 · 第十题 · 基于多源数据融合的社区智慧养老健康监测平台

## 1 概述

### 1.1 项目目的与目标

同一位老人的测量结果可能散落在本人记录、家属消息与医生档案里。医生需要知道谁在何时测量了什么，也需要区分多次上报和多次测量。平台按老人和测量时间汇集记录，支持负责医生核对异常、联系家庭并向指定接收人发送建议。系统定位为教学原型，使用虚构信息，不用于诊断。

| 目标 | 验收办法 | 对应需求 |
|----|----|----|
| 四类身份按职责操作 | 两位医生分别负责不同老人，验证四类身份登录、越权拒绝和解除绑定后权限回收。已发布公告可读，撤下后不再可见 | F01–F03 |
| 三方数据来源可追溯 | 同一老人由本人、家属、医生各录一条，时间轴有三条且保留来源、测量时间、录入人。重复上报有提示 | F04–F05 |
| 标记异常并展示趋势 | 用包含上下限及两侧数值的固定样本验证预警；选定时段的均值、条数和异常数与手算一致 | F06–F07 |
| 完成医生到家庭的反馈 | 演示一轮双向沟通和一份医生确认后的报告。指定用户收到，另一家庭无法读取消息、附件或报告 | F08–F09 |
| 可交付、可复现 | 在另一干净目录完成一次初始化、启动和业务演示，九项功能都有测试记录，三项模块各有一张控制流图和对应记录表 | 全部 |

### 1.2 功能范围及过程规划

![图1-1 功能结构](figures/颐脉ElderPulse-六章技术报告/fig-1-1.png)

图1-1 功能结构

采用增量开发。第一天按角色走查原型，评审对象权限和接口样例。第二天交付从录入到趋势分析的第一版。第三天接入报告、沟通和附件，冻结功能，交叉测试。第四天修复、复测和交付。每天最后 20 分钟核对任务表、登记缺陷和次日依赖。穿戴设备本期仅预留来源，实际硬件、诊断模型和公网运营不纳入验收。

## 2 可行性分析

### 2.1 社会与环境

老人需要少步骤、文字清晰的录入方式；家属需要清楚当前代录对象。页面显示当前老人、数据来源和测量时间，异常同时用文字标注。拟通过纸面或页面走查检查误选老人和误发报告的风险。健康资料、录音和图片涉及个人隐私，演示只用虚构记录和自制素材。终端可能共用，退出后清除会话及敏感页面状态。网络中断须提示提交结果待核对，不自动重复写入。真实社区部署前另行评估授权、保存期限、运维和合规条件。

### 2.2 经济与资源

按 32 学时排为四天、每天两个半天，三人共 96 人学时。按现有电脑、开发工具、仓库及本地 MySQL 可用估计，新增云服务、设备及许可采购预算为 0 元；不含已有硬件、网络、电费和人力折算。主要投入为三人时间。一次录入可同时供趋势、异常和报告复用，预期减少重复整理工作，实际节省量须通过使用测试验证。

| 用途                      | 计划人学时 |
|---------------------------|-----------:|
| D1 需求、架构、接口及骨架 |         24 |
| D2 核心开发与联调         |         24 |
| D3 集成及模块测试         |         24 |
| D4 复测、文档、部署与交付 |         24 |

### 2.3 技术

采用 JDK 17、Maven、Spring Boot 3 和 Vue 3，接入 MyBatis-Plus 和 MySQL 8。原计划的 Element Plus 与 ECharts 在桌面实现中改用 Vue 组件和原生 SVG。Git 管理变更，Mermaid 绘制流程和架构，UML 类模型可用 StarUML 维护。前端先接虚构样例，数据库结构由 B 统一维护。主要难点为关系鉴权、单位一致性、报告推送范围和浏览器录音支持。分别以跨账号用例、固定样本核对、收件人复查和提前试录验证。

## 3 方案选择

| 维度 | 方案一：前后端分离的单体服务（采用） | 方案二：Spring MVC + Thymeleaf 服务端渲染 |
|----|----|----|
| 功能与交互 | REST 提供统一数据，Vue 复用表单与图表，适合局部刷新会话和时段统计 | 同样可覆盖九项需求，表单提交简单，动态图表与聊天仍需脚本 |
| 架构和平台 | 浏览器、Vite、Java 服务、MySQL；前后端可按样例并行 | Java 服务同时生成页面，仅需一个 Web 部署点，模板与控制器改动需协调 |
| 分析设计及工具 | 用例、类图、E-R 图和接口样例，Mermaid、StarUML、Git | 同样建模，另需明确模板变量和表单绑定 |
| 系统检验 | JUnit、MockMvc、接口回归及跨域联调，页面走查 | JUnit、模板渲染、表单校验与浏览器回归 |
| 约束与成本 | 需限制允许来源，处理接口变更；三人可按技术职责同步开发 | 同源部署方便，页面更新依赖 Java 工程，协作冲突风险较高 |
| 社会与隐私 | 两种方案均需后端按对象鉴权、适老化显示、文件访问控制和虚构数据 | 同左，还需避免模板输出无权查看的隐藏字段 |

选择方案一。四天内 B、C 可独立开展数据建模与页面工作，A 用稳定的接口样例降低等待时间。业务通过 HTTP 收发，站内通知随业务落库。事务提交后由 WebSocket 提示在线端刷新，断线后可通过 HTTP 补查。

## 4 进度计划

项目按四个教学日安排，每个时段为 4 学时，覆盖设计评审、跨角色联调、测试与报告整理。

| 甘特图                  | D1上 | D1下 | D2上 | D2下 | D3上 | D3下 | D4上 | D4下 |
|-------------------------|------|------|------|------|------|------|------|------|
| T1 需求及范围           | ■    |      |      |      |      |      |      |      |
| T2 设计与骨架           |      | ■    |      |      |      |      |      |      |
| T3 授权、录入、图表原型 |      |      | ■    |      |      |      |      |      |
| T4 预警、统计与公告     |      |      |      | ■    |      |      |      |      |
| T5 报告、沟通和集成     |      |      |      |      | ■    |      |      |      |
| T6 模块测试、缺陷记录   |      |      |      |      |      | ■    |      |      |
| T7 复测、部署验证       |      |      |      |      |      |      | ■    |      |
| T8 打包、交付           |      |      |      |      |      |      |      | ■    |
| 文档与审查              | ■    | ■    | ■    | ■    | ■    | ■    | ■    | ■    |

### 活动网络图

![图1-2 活动网络图](figures/颐脉ElderPulse-六章技术报告/fig-1-2.png)

图1-2 活动网络图

按半天一个节点、每节点 4 学时估算，关键路径之一为需求评审 → 设计与接口约定 → 授权与录入接口 → 预警统计与页面联调 → 报告与沟通集成 → 现场测试 → 复测部署 → 打包交付，共 32 学时。A 集中承担后端开发，优先交付登录和录入接口。B 提前交付统计 SQL 与预期结果，C 使用样例并行开发。若联调延迟，先取消可选扩展，保留回归和验收时间。

## 5 人员组织

项目组按技术职责分工。刘梦阳负责架构与后端，梁雯惠负责需求、详细设计、数据库与测试，程婉芯负责桌面前端并补充联系人接口。

| 工作 | 负责人 | 审查人 |
|----|----|----|
| 项目计划、架构、全部后端业务、API 文档、后端单测及集成 | A（组长） | B |
| 部署、系统集成与提交包 | A | C |
| 需求分析、UML、数据库设计、建表及统计 SQL、模拟数据脚本 | B | C 审需求和原型一致性，A 审数据库及设计 |
| 测试计划、自动化接口测试、回归、测试报告和六章报告汇总 | B | A |
| 全部前端页面、路由、接口调用、图表、聊天交互及页面联调 | C | A |
| 页面截图、交互说明及前端验收记录 | C | B |

三名成员通过独立分支协作。第六章列出代表性提交与个人成果。

# 第二章 需求规格说明书

## 1．系统功能需求

### 1.1 用户需求描述

颐脉 ElderPulse 面向社区居家养老场景。课程设计以虚构家庭和诊疗关系为基础，模拟老人自录、家属代录和医生补录。系统按实际测量时间汇总读数，支持趋势查询、异常预警和医患沟通。

系统有四类用户角色。ADMIN 是管理员，DOCTOR 是家庭医生，ELDER 是老人，FAMILY 是家属。四类角色用同一个登录入口进入系统。服务端通过会话令牌校验身份。开发基线采用 Sa-Token。接口统一加 /api 前缀。

管理员维护老人、家属和医生的账号。管理员分配医生负责哪些老人，也绑定家属和老人。管理员还发布健康知识和通知公告。

老人查看自己的健康档案，自己录入血压和血糖等数据。家属替已绑定的老人代录数据。医生补录和维护自己负责老人的数据。这三条渠道的数据都关联到同一个老人和同一份档案。本期按收缩压和舒张压分项人工录入。

医生为老人设置指标上下限。系统在新数据提交时判断是否越界，并标出异常。医生按老人、指标和起止日期查看趋势。医生写健康建议报告并发送给指定的老人或家属。老人、家属和负责医生之间可以收发消息、查看历史记录。

系统按对象控制数据权限。老人只能看本人的数据。家属只能看已绑定老人的数据。医生只能管理自己负责的老人。绑定或分配关系解除后，原有访问立即失效。 管理员的账号维护权限与健康数据读取权限分别授予。报告仅向指定老人或有效绑定家属发送。

系统的技术选型已经确定。后端用 Spring Boot 3、JDK 17 和 MyBatis-Plus。前端用 Vue 3 和 Vite。数据库用 MySQL 8，库名为 elder_pulse。后端端口是 8080，前端端口是 5173。

### 1.2 初始功能提取

项目组按团队约定的 F01 至 F09 编号整理功能。三人共用这一套编号。每项功能都写清输入、处理和输出，并给出完成标准。功能需求点见表2-1。

**表2-1　功能需求点列表**

| **编号** | **功能名称** | **使用角色** | **输入** | **处理** | **输出** | **完成标准** |
|:--:|----|:--:|----|----|----|----|
| F01 | 登录、账号与角色 | 全部角色、ADMIN | 账号、密码、账号信息、操作指令 | 校验身份并建立会话；管理员新建、修改、查询和停用账号 | 令牌、角色主界面、账号列表与操作结果 | 四种身份分别登录，禁用账号无法登录 |
| F02 | 医患分配、家庭绑定、数据权限 | ADMIN | 老人编号、医生编号、家属编号 | 建立或解除分配与绑定关系；后端按对象鉴权 | 关系列表、允许或拒绝访问 | 老人仅看本人，家属仅看已绑定老人，医生仅管理负责老人，解除关系后访问失效 |
| F03 | 健康知识与公告 | ADMIN、全部角色 | 标题、正文、发布状态、浏览请求 | 管理员发布、编辑、撤下；普通用户读取已发布内容 | 公告列表、公告详情、发布结果 | 管理员可发布编辑撤下，普通用户可查看已发布内容 |
| F04 | 健康档案 | DOCTOR、ELDER | 档案查询请求、病史与过敏史等修改内容 | 医生查看和维护负责老人的档案；非负责医生拦截 | 档案详情、更新后的档案 | 医生可查看维护负责老人档案，非负责医生不可查看或修改 |
| F05 | 多源录入和维护 | ELDER、FAMILY、DOCTOR | 指标类型、指标值、单位、测量时间 | 老人自录、家属代录、医生补录。仅负责医生可填写原因作废误填项并重新录入 | 录入结果、历史记录列表 | 统一单位并保留来源、录入人和时间。重复提示确认，作废保留原值并排除统计 |
| F06 | 阈值及预警 | DOCTOR | 指标名称、下限、上限、新提交的数据 | 医生设置上下限；提交时比较并标识异常 | 阈值配置、警示标识、预警记录 | 验证上下限相等、刚越界、无配置和非法输入等情形 |
| F07 | 趋势和分析 | DOCTOR | 老人编号、指标、起止日期 | 按时段查询并计算趋势、均值和异常次数 | 趋势图表、统计数值、无数据提示 | 用固定数据手算核对，无数据时给出提示 |
| F08 | 健康建议报告 | DOCTOR、ELDER、FAMILY | 所选时段、建议内容、发送时指定的收件人 | 医生可保存私有草稿或直接发送；发送时生成摘要并核对收件人 | 草稿、已发报告、站内通知 | 仅当前负责的原作者可维护草稿；已发报告仅向获授权的收件人和负责医生开放 |
| F09 | 医患沟通 | ELDER、FAMILY、DOCTOR | 关联老人、按姓名和角色选择的联系人、文字、图片或语音 | 按关联老人和双方账号分隔会话及附件，实时校验关系 | 消息历史、附件、WebSocket 更新提示 | 同一医生和家属的不同老人会话相互隔离，解绑或改派后原会话访问被拒绝 |

F01 至 F09 统一按技术职责分工。A 负责全部后端业务、接口、集成与部署。B 负责需求分析、设计、数据库、样例数据和测试验收，并汇总技术报告。C 负责全部前端页面、接口联调和交互验收。

### 1.3 功能需求描述

**（1）用例模型**

项目组用面向对象方法做用例分析。参与者为老人（ELDER）、家属（FAMILY）、家庭医生（DOCTOR）和管理员（ADMIN）。系统总体用例图见图2-1。

![图2-1　系统总体用例图](figures/图2-1_系统总体用例图.png)

图2-1　系统总体用例图

四类角色共用 F01 登录入口。图 2-1 以登录成功作为业务用例的共同前置条件。老人可查看本人档案和趋势。有效绑定家属可查看获授权的档案和趋势。两类角色均可人工录入、与负责医生沟通、查看公告及发给自己的报告。医生使用健康档案维护、健康数据补录与维护、阈值设置、健康趋势分析、报告生成与发送等用例。管理员使用账号管理、医患分配与家庭绑定、公告管理用例。健康数据验收覆盖三个来源的人工录入。

异常预警与多源健康数据录入与维护之间是扩展（extend）关系。数据提交后，系统判断是否越界，越界时才执行预警。

**（2）核心用例描述**

项目组对五个核心用例做了详细描述，见表2-4 至表2-8。

**表2-4　用例UC-01”多源健康数据录入与维护”描述**

| **项目** | **内容** |
|:--:|----|
| 用例编号 | UC-01 |
| 用例名称 | 多源健康数据录入与维护（F05） |
| 参与者 | 老人、家属、家庭医生 |
| 简要说明 | 老人自录、家属代录、医生补录及维护血压和血糖等记录 |
| 前置条件 | 用户已登录且会话有效；老人已建立健康档案；权限关系有效 |
| 基本事件流 | （1）用户进入录入页面；（2）系统展示指标字典和单位；（3）用户填写指标值与测量时间，系统按会话确定来源及录入人；（4）用户提交；（5）系统校验格式和权限；（6）系统检查重复记录并提示确认；（7）系统保存记录并关联老人档案；（8）系统提示成功并展示最新数据。 |
| 备选事件流 | （5a）格式非法或无权限：系统拒绝并提示；（6a）疑似重复：用户确认后保存，或取消；（7a）数据越界：系统生成预警，参见UC-02。 |
| 后置条件 | 记录保存成功，来源、录入人和测量时间完整；异常数据带预警记录 |

**表2-5　用例UC-02”阈值及预警”描述**

| **项目** | **内容** |
|:--:|----|
| 用例编号 | UC-02 |
| 用例名称 | 阈值及预警（F06） |
| 参与者 | 家庭医生、系统 |
| 简要说明 | 医生设置上下限，系统在数据提交时判断并标识异常 |
| 前置条件 | 医生已登录且负责该老人；指标字典已存在 |
| 基本事件流 | （1）医生进入阈值设置页面；（2）医生选择老人和指标；（3）医生填写下限和上限；（4）系统校验上下限关系；（5）系统保存配置；（6）新数据提交时，系统读取配置并比较；（7）数据越界时生成预警记录并给出警示标识。 |
| 备选事件流 | （4a）下限大于上限或非法输入：系统提示重填；（6a）无个人阈值时使用可用的默认阈值；二者都缺失时标为未评估；（6b）等于边界或范围内：不生成预警。 |
| 后置条件 | 阈值可查询；异常记录带警示标识，预警记录可查 |

**表2-6　用例UC-03”健康档案维护”描述**

| **项目** | **内容** |
|:--:|----|
| 用例编号 | UC-03 |
| 用例名称 | 健康档案维护（F04） |
| 参与者 | 家庭医生、老人 |
| 简要说明 | 医生查看和维护负责老人的基本健康档案 |
| 前置条件 | 医生已登录；医患分配关系有效 |
| 基本事件流 | （1）医生选择负责的老人；（2）系统校验分配关系；（3）系统展示档案；（4）医生修改病史、过敏史等内容；（5）医生提交；（6）系统保存并提示成功。 |
| 备选事件流 | （2a）非负责医生或关系已解除：系统拒绝并提示；（5a）必填项为空：系统提示补齐。 |
| 后置条件 | 档案更新成功，老人可查看本人档案。已绑定家属的可见字段由评审确认 |

**表2-7　用例UC-04”健康建议报告生成与推送”描述**

| **项目** | **内容** |
|:--:|----|
| 用例编号 | UC-04 |
| 用例名称 | 健康建议报告生成与推送（F08） |
| 参与者 | 家庭医生、老人、家属 |
| 简要说明 | 医生按时段生成摘要，编辑建议并发送，指定收件人站内收到 |
| 前置条件 | 医生已登录且负责该老人；所选时段有健康数据 |
| 基本事件流 | （1）医生选择老人、指标和起止日期；（2）系统查询数据并生成趋势与摘要；（3）医生填写建议内容；（4）医生按姓名和角色选择老人或绑定家属并确认发送；（5）系统保存报告；（6）系统生成站内通知；（7）收件人查看报告。 |
| 备选事件流 | （2a）时段无效或时段内无数据：系统提示更换；（4a）收件人无权限：系统拒绝；（6a）发送失败：已有草稿保留可重试，直接发送失败回滚。 |
| 后置条件 | 报告已保存，指定收件人可读，其他人不可读 |

**表2-8　用例UC-05”医患沟通”描述**

| **项目** | **内容** |
|:--:|----|
| 用例编号 | UC-05 |
| 用例名称 | 医患沟通（F09） |
| 参与者 | 老人、家属、家庭医生 |
| 简要说明 | 老人或家属与负责医生双向收发消息并查看历史 |
| 前置条件 | 用户已登录；存在有效的沟通关系 |
| 基本事件流 | （1）用户进入沟通界面；（2）系统展示会话列表；（3）用户选择会话；（4）用户输入文字、图片或语音；（5）用户发送；（6）系统校验会话权限并保存；（7）接收方读取消息或附件。 |
| 备选事件流 | （4a）附件超过限制：系统提示压缩或重选；（6a）无关账号读取会话或附件：系统拒绝；（7a）接收方不在线：系统保留消息，上线后查看。 |
| 后置条件 | 消息和附件保存成功，双方可查历史 |

**（3）分析类模型**

项目组在用例分析的基础上建立分析类模型。边界类负责用户与系统的交互。控制类负责业务逻辑。实体类负责业务数据。系统分析类图见图2-2。

![图2-2　系统分析类图](figures/图2-2_分析类图.png)

图2-2　系统分析类图

分析类的主要成员和职责见表2-9。实体类与 elder_pulse 库中的表一一对应。

**表2-9　分析类说明列表**

| **类名** | **类型** | **主要成员与职责** |
|:--:|:--:|----|
| 登录与账号管理界面 | 边界类 | 成员：账号、密码、账号列表；职责：收集登录信息，供管理员维护账号 |
| 健康数据录入界面 | 边界类 | 成员为指标值、测量时间和结果。提交测量时展示单位，并按权限展示历史与来源 |
| 健康档案界面 | 边界类 | 成员：档案字段；职责：展示和维护基本健康档案 |
| 统计分析界面 | 边界类 | 成员：老人、指标、起止日期、趋势图；职责：输入查询条件并展示图表 |
| 沟通界面 | 边界类 | 成员：会话列表、消息内容；职责：收发文字、图片和语音 |
| 管理后台界面 | 边界类 | 成员：账号、分配关系、公告；职责：提供账号、关系和公告的操作入口 |
| 用户与权限控制器 | 控制类 | 成员为角色、状态、会话标识；职责：登录校验、账号维护、按对象鉴权 |
| 健康数据控制器 | 控制类 | 成员：记录、档案、指标字典；职责：档案维护与多源数据保存，统一单位与来源 |
| 预警控制器 | 控制类 | 成员：阈值配置、预警记录；职责：比较数据与上下限，生成预警 |
| 沟通控制器 | 控制类 | 成员：消息、会话权限；职责：消息保存、推送与权限校验 |
| 统计报告控制器 | 控制类 | 成员：查询结果、报告、通知；职责：时段统计、生成摘要和报告、站内推送 |
| 公告控制器 | 控制类 | 成员：标题、正文、状态；职责：公告发布、编辑与撤下 |
| 用户 | 实体类 | 成员：用户ID、用户名、密码哈希、角色、状态、实名信息；职责：存储账号与角色 |
| 家庭绑定 | 实体类 | 成员：绑定ID、家属ID、老人ID、状态；职责：存储家属与老人的绑定关系 |
| 医患分配 | 实体类 | 成员：分配ID、医生ID、老人ID、状态；职责：存储医生负责老人的关系 |
| 老人健康档案 | 实体类 | 成员：档案ID、老人ID、病史、过敏史；职责：存储基本健康信息 |
| 健康数据记录 | 实体类 | 成员：记录ID、老人ID、指标ID、指标值、测量时间、来源、录入人；职责：存储三方录入的数据 |
| 指标字典 | 实体类 | 成员：指标ID、编码、名称、单位；职责：统一指标与单位 |
| 阈值配置 | 实体类 | 成员：配置ID、老人ID、指标ID、下限、上限；职责：存储正常范围 |
| 预警记录 | 实体类 | 成员：预警ID、记录ID、异常类型、处理状态；职责：存储异常及处理情况 |
| 消息 | 实体类 | 成员：消息ID、发送人、接收人、内容、类型、状态；职责：存储沟通消息 |
| 健康建议报告 | 实体类 | 成员：报告ID、老人ID、医生ID、时段、摘要、建议、收件人、状态；职责：存储报告与送达状态 |
| 站内通知 | 实体类 | 成员：通知ID、用户ID、标题、内容、已读；职责：仅列本人未读通知，支持单条或全部标为已读 |
| 公告 | 实体类 | 成员：公告ID、标题、正文、发布人、状态、发布时间；职责：存储健康知识与通知 |

## 2．系统性能需求

系统除了功能需求，还要满足性能、安全和可靠性要求。性能需求点见表2-2。下表为计划验收目标。实测数据与未测项目见系统测试报告。

**表2-2　性能需求点列表**

| **编号** | **性能名称** | **使用部门** | **使用岗位** | **性能描述** | **检验指标** | **检验方式** |
|:--:|:--:|:--:|:--:|----|----|----|
| P01 | 响应时间 | 全系统 | 全部岗位 | 常规查询页面的响应速度 | 平均响应时间不超过2秒，最长不超过5秒 | JMeter 或脚本测试接口 |
| P02 | 数据处理时间 | 健康数据管理 | 老人、家属、家庭医生 | 数据从提交到保存完成的处理时间 | 保存接口的常规请求目标为 1 秒以内，按同一组样本记录均值与 P90 | 接口测试 |
| P03 | 并发用户数 | 全系统 | 全部岗位 | 系统支持的并行操作使用者数量 | 100个并发用户正常使用，无错误响应 | JMeter 或脚本并发测试 |
| P04 | 数据精度 | 健康数据管理 | 老人、家属、家庭医生 | 健康指标的记录与统计精度 | 数据库保留两位小数，均值四舍五入到两位小数，页面按指标单位展示 | 固定样例手算核对 |
| P05 | 安全性 | 全系统 | 全部岗位 | 密码加盐哈希存储，越权访问全部拦截 | 密码不明文存储，越权请求拦截率100% | 安全用例测试 |

## 3．系统界面与接口需求

### 3.1 界面需求

系统采用 B/S 架构。用户通过浏览器访问。前端用 Vue 3 和 Vite，趋势图使用原生 SVG。界面为图形界面风格。界面设计遵循方便、简洁、美观、一致的原则，并针对老人做适老化设计。具体要求如下。

（1）输入设备为键盘和鼠标。老人使用的界面保留大字体和大按钮，主要操作在 3 次点击内完成。

（2）输出设备为桌面显示器。

（3）显示风格：Web 图形界面，整体风格简洁统一，主色调采用温和的暖色系。

（4）在桌面浏览器中验收，基准分辨率为 1920×1080。

（5）输出格式：列表、表单、趋势图表（折线图、柱状图）和报告页面。

### 3.2 接口需求

后端接口统一加 /api 前缀。受限请求在 Authorization 请求头携带 Bearer 令牌。接口用 RESTful 风格和 JSON 数据格式。外部接口需求点见表2-3。 接口使用带偏移量的 ISO 8601 时间。统计从 start 起至 end 前，含结束当天的日期筛选使用次日零点作为 end。

**表2-3　外部接口需求点列表**

| **编号** | **接口名称** | **接口规范** | **接口标准** | **入口参数** | **出口参数** | **传输频率** |
|:--:|----|----|----|----|----|----|
| IF02 | 消息通知接口（预留） | 短信网关接口 | HTTPS+JSON | 手机号、通知内容 | 发送结果状态码 | 事件触发，含预警和报告推送 |
| IF03 | 附件上传下载接口 | /api 前缀的受保护接口 | 上传为 multipart/form-data，下载为二进制，使用 Bearer 令牌 | 图片或语音文件、会话ID | 附件标识，受鉴权的下载内容 | 用户上传或读取时触发 |
| IF04 | 时段统计查询接口 | RESTful HTTP，/api 前缀 | HTTPS 与 JSON，使用 Bearer 令牌 | 老人编号、指标、起止日期 | 趋势序列、均值、异常次数 | 获授权用户查询时触发 |

业务读写与历史查询使用 HTTP。站内通知与业务数据一同保存，事务提交后通过 WebSocket 将更新事件推给在线收件人。客户端收到事件或重连后，按权限补查本人未读通知与业务详情。

## 4．目标系统假设与约束条件

（1）法律法规方面：系统涉及老人的身份信息和健康数据，属于敏感个人信息。系统遵守《中华人民共和国个人信息保护法》和《中华人民共和国数据安全法》。系统落实实名制要求，遵循数据最小化收集原则。演示数据用虚构样例，不提交真实密钥或个人健康数据。

（2）权限与安全方面：系统按会话令牌识别账号，后端按对象鉴权。老人仅看本人，家属仅看已绑定老人，医生仅管理负责老人，关系解除后访问失效。密码加盐哈希存储。管理员可禁用账号，禁用后无法登录。

（3）硬件软件环境方面：后端用 Spring Boot 3、JDK 17 和 MyBatis-Plus。前端用 Vue 3 和 Vite。数据库用 MySQL 8，库名为 elder_pulse。后端端口 8080，前端端口 5173。接口统一加 /api 前缀。运行环境为普通服务器（4核CPU、8GB内存起步）。用户端使用 Chrome、Edge 等主流浏览器。

（4）可利用的信息和资源：课程提供开发环境和指导书。项目组用 Git 管理版本，用 AI 辅助工具辅助开发。三人共用同一份功能编号、接口样例和数据库脚本。

（5）范围控制：本期提供单体 Web 系统，包含 HTTP 消息收发、历史查询和 WebSocket 更新提醒。导出 PDF、大屏等放在全部验收通过之后。健康数据和阈值均为演示样例。

（6）交付时间：项目按课程教学安排，在学期结束前完成交付，具体节点以课程通知为准。

## 5．需求核验

梁雯惠对照课程题目和业务流程，逐项核对 F01 至 F09 的输入、处理、输出及角色权限。

用例模型涵盖四种角色。分析模型中的实体类与数据库表逐一对应，界面类和控制类分别描述交互与业务处理。

本期采用桌面浏览器和手工录入，保留仪器接入接口。

报告草稿仅作者可见。正式发送时，服务端重新核验联系人与老人的有效关系。

关系解除后，原家属不能继续查看对应老人的档案、测量和会话附件。

性能验收覆盖查询、保存、并发访问、统计精度及访问控制。

# 第三章 设计规格说明书

## 后端结构

版本 [02651b6](https://github.com/liujiang781/ElderPulse/commit/02651b6)。后端是一个 Spring Boot 应用。根包 [cn.elderpulse](https://github.com/liujiang781/ElderPulse/tree/aafe767/backend/src/main/java/cn/elderpulse) 下，`common` 定义响应、分页和异常处理，`config` 配置 Web、数据库和消息连接，`security` 校验会话与对象权限，`demo` 提供独立的演示数据。业务代码按职责放在 `modules` 下。

| 模块 | 业务边界 | 主要入口 |
|----|----|----|
| user | F01 登录及账号管理、F02 医生分配和家属绑定 | AccountService、RelationService |
| notice | F03 发布、编辑、撤下和查询公告 | NoticeService |
| health | F04–F08 档案、测量、预警、统计与报告 | HealthService、ReportService、domain/HealthRules |
| chat | F09 消息、历史与各模块共用的站内通知 | MessageService、Inbox、websocket/NotificationSocket |
| file | F09 附件上传、类型检查和受控读取 | AttachmentController、AttachmentStore |

以 `modules/health` 为例，`controller` 接收参数，`service` 声明业务接口，`service/impl` 组织权限检查与事务，`domain` 保存不依赖数据库的规则。Mapper 接口放在 `mapper`，复杂查询放在 `resources/mapper/health`。附件由文件系统保存，file 模块无需数据库 Mapper。

## 模型命名与接口边界

| 目录 | 命名与职责 | 示例 |
|----|----|----|
| model/request | 动作名加 Request，接收输入并声明校验条件 | ReportDraftRequest 保存日期和建议，ReportSendRequest 接收收件人 |
| model/entity | 使用表对应的领域名，映射持久化字段 | HealthReport 对应 health_report，初次保存由数据库生成 report_id |
| model/response | 返回内容加 Response，仅暴露本接口允许读取的字段 | ReportDraftResponse 返回草稿，ReportSentResponse 返回发送结果 |

Java 类名用大驼峰，方法、字段和 JSON 键用小驼峰，表名及列名用小写下划线。包名全小写。接口使用 /api 前缀，返回值由 ApiResult 包装，分页使用 PageResult。服务端从会话及有效关系取得身份，客户端提交的老人编号只用于指定访问对象。

| 术语                   | 约定                                               |
|------------------------|----------------------------------------------------|
| userId                 | 登录主体的账号标识                                 |
| elderId                | 健康数据所属老人的业务标识，与操作者账号区分       |
| operatorId             | 实际录入或修改的账号，由服务端确定                 |
| measuredAt / createdAt | 测量发生时间 / 系统保存时间                        |
| 来源                   | 本人、家属、医生；预留设备来源。与指标类型分开保存 |

## 业务调用关系

![图3-1 后端业务调用关系](figures/颐脉ElderPulse-六章技术报告/fig-3-1.png)

图3-1 后端业务调用关系

**报告发送。** 草稿只对仍负责该老人的原作者开放。创建时不选择收件人、不生成摘要。编辑和发送先检查负责关系，再按作者和老人锁定报告行。发送时验证收件人、建议和时段，按指标汇总，更新原报告并写入通知。已发送返回 409。指标未评估时仍计入条数和均值，单列未评估数量。直接发送与草稿发送复用同一套摘要和投递逻辑。

**会话与附件。** 每次操作都须传 elderId。AccessGuard 检查双方面向该老人的当前关系，一方必须是负责医生，另一方必须是老人本人或有效绑定家属。消息以老人和双方账号筛选，附件按老人和排序后的账号对分目录。解绑或改派后重新请求返回 403。

## ADR-03 通知传输

页面需要及时获知预警、消息和报告。固定间隔短轮询会在无人发消息时持续产生请求，间隔越长提示越迟。采用 HTTP 处理业务读写、WebSocket 提醒刷新、MySQL 保留通知的方案。代价是客户端需处理连接认证和断线恢复。本期不要求周期性轮询。

1.  客户端连接 `/ws/notifications`，10 秒内用首帧发原始令牌，收到 READY 后监听事件。令牌不进入 URL。
2.  Inbox 将通知和业务数据一起保存，提交后向收件账号推送 MESSAGE、ALERT 或 REPORT。回滚时不推送。事件不携带健康数据或聊天正文。
3.  客户端收到提示后通过带 Bearer 令牌的 HTTP 接口刷新。重连后应主动读取 GET /api/notifications，再按权限获取详情。桌面端断线补查通过四角色联调验证。

## 部署与运行

![图3-2 HTTP 与 WebSocket 部署](figures/颐脉ElderPulse-六章技术报告/fig-3-2.png)

图3-2 HTTP 与 WebSocket 部署

本机使用 JDK 17。dev,demo 只提供开发预览，dev,mysql 用于业务联调，mysql 启用数据源。仅非 mysql 环境排除数据源自动配置。数据库参数通过环境变量或外部私有配置传入。部署步骤见[后端接入说明](https://github.com/liujiang781/ElderPulse/blob/aafe767/docs/后端接入说明.md)。

相关材料：[项目计划](https://github.com/liujiang781/ElderPulse/blob/aafe767/docs/01-项目开发计划书.md)、[权限与约束](https://github.com/liujiang781/ElderPulse/blob/aafe767/docs/02-权限与约束.md)、[接口约定](https://github.com/liujiang781/ElderPulse/blob/aafe767/docs/接口约定.md)。

## 架构决策记录

| 编号 | 决策与备选 | 取舍与后果 |
|----|----|----|
| ADR-01 | 采用可分模块的 Spring Boot 单体与独立前端。备选是同源模板或服务拆分。 | 四天课程内优先统一事务和减少部署环节。前后端可并行，接口、跨源配置及测试环境需同步。 |
| ADR-02 | 采用 MySQL 关系模型保存测量及授权关系。备选是文件或文档库。 | 约束和事务支撑关联查询及样本复现。需要维护索引与初始化顺序，设备数据增长后再评估归档。 |

## 可选 Redis 与数据一致性

单机演示使用 mysql，Sa-Token 在进程内维护登录会话。启用 mysql,redis 后，多个实例可使用同一 Redis 会话库，客户端仍携带 Bearer 令牌，超时为 7200 秒。账号状态和老人关系按请求校验，各实例维护本地 WebSocket 连接，启用 Redis 时通过 Pub/Sub 转发跨实例提示。Redis 故障时不会自动切换到内存认证。切回单机配置需重启并重新登录。

趋势和报告只缓存公共指标字典，以标准指标编码区分条目，默认 60 秒过期。字典变更后可删除对应键或等待过期。测量与阈值写入直接读取当前字典。健康数据、统计结果和授权关系不进入缓存，原有 MySQL 表结构不变。

限流采用自首次请求起算的 60 秒固定窗口。登录按直接连接 IP 计数，每分钟 30 次。提交测量和发送消息按账号跨令牌计数，每分钟分别为 120 和 60 次。参数校验失败也计数，超限返回 HTTP 429 和 Retry-After。共享出口部署需按实际登录规模评估上限。

### ADR-04 可选共享会话与限流

**问题。** 本地内存会话不能被第二个进程识别。课程组成员也需要能在只有 MySQL 的电脑上调试。

**选择。** 默认 mysql 保留内存会话。mysql,redis 采用 Sa-Token Redis DAO，令牌有效期配置为 7200 秒。Redis Lua 脚本在一次执行中计数并设置首次过期时间，以 IP 限登录、以账号限测量和聊天写入。超过额度返回 429 和 Retry-After。

**代价。** 启用后共享会话依赖 Redis，不自动切回内存。固定窗口在边界处可能出现短时突发。压力测试应记录限额，避免把策略拦截误判为数据库故障。

### ADR-05 缓存公共指标，实时判断授权

**问题。** 多次查询趋势会重复读取指标字典，但家庭关系和医生分配可以随时变化。

**选择。** 仅缓存符合编码条件的公共字典，默认 60 秒。写入校验直接读取有效字典与阈值。账号状态、个人档案、测量结果和授权关系不进入该缓存。

**代价。** 字典变更后，查询显示可能短暂滞后。可按指标清除缓存或等待过期。该策略无法消除同一老人并发写入时的锁等待。

### ADR-06 事务提交后传递更新提示

**问题。** 实例 A 无法直接向实例 B 持有的 WebSocket 连接写入；提交前推送可能导致客户端读不到已通知的数据。

**选择。** 持久化通知与业务数据共同提交。提交后向本机连接推送，同时在 Redis 模式下发布包含实例标识、收件账号、事件类型和追踪号的提示。订阅端忽略自身发布的提示，只向本机对应账号转发。正文和附件始终走授权 HTTP 接口。

**代价。** Pub/Sub 不持久化消息，离线接收依赖 HTTP 补查。两实例需使用相同频道，不同环境使用不同频道。附件仍在本地目录，跨节点下载需要共享存储或明确的路由安排。双实例通知验证不代表整个系统已实现高可用。

### ADR-07 独立管理端口与请求追踪

**问题。** 跨节点通知难以仅靠前端现象定位。把业务数据写入日志会扩大敏感信息的接触范围。

**选择。** 业务请求生成 UUID，响应返回 X-Trace-Id，MDC 关联路由模板、状态码和耗时。事件携带同一追踪号，使接收端日志可回查。管理服务绑定本机独立端口，仅开放 health、metrics。指标按事件类型统计，不使用用户编号作为标签。

**代价。** 查询需要访问对应实例的日志。当前实现未部署外部链路追踪平台。单次请求耗时达到 1000 毫秒或出现服务端错误时记 WARN，需结合数据库和连接池指标继续定位。

## 建模说明

设计模型根据权限规则、业务接口与 MySQL 约束建立，类名和方法名以合并版本源码为准。

## 设计类和协作

后端接口按 main 的 `02c95e8` 核对。F05、F08、F09 的实现边界及验收规则见下文。

![图3-3 设计类依赖](figures/颐脉ElderPulse-六章技术报告/fig-3-3.png)

图3-3 设计类依赖

| 类或组件 | 主要属性与方法 | 持久化与约束 |
|----|----|----|
| `AccessGuard` 与 `AccessDirectory` | 账号、角色、归属及关系查询 | 每次按目标老人及当前关系授权 |
| `RecordContext` 与 `HealthRules` | 窗口最小值、最大值及阈值，match 判重，evaluate 判定预警 | 规则使用同一单位；跨来源冲突保留历史 |
| `HealthServiceImpl` | `record` 保存测量及预警，voidRecord 作废单项，`stats` 查询趋势和摘要，`configure` 设置阈值 | 测量、预警及站内通知在同一事务写入 |
| `ReportServiceImpl` | `send` 校验收件人、生成区间摘要并发送，`list` 查询可见报告 | 草稿仅原作者可维护，发送时锁行并在同一事务写入已发报告及通知 |
| `MessageServiceImpl` 与 `AttachmentStore` | `send`、`history`、`notifications`，markRead 仅标记本人的未读通知 | 业务按医患和家庭绑定校验，附件通过受控引用读取 |

## 联系人选择与对象权限

ContactController 通过 GET /api/elders/{elder}/contacts 返回 userId、displayName、role。AccessGuard 先校验当前账号对目标老人的权限。医生看到老人本人和有效绑定家属，老人及家属仅看到当前负责医生。停用账号不进入名单，管理员无权读取该名单。管理员维护关系使用独立的老人目录。

聊天和报告使用姓名与角色选择，客户端在请求中传内部编号。报告收件人不在当前名单时禁用发送，草稿允许不选收件人。仅一位联系人时聊天可自动打开。老人变化后重新查询，发送、历史及附件下载仍需后端独立鉴权。

## 预警状态

![图3-4 预警状态](figures/颐脉ElderPulse-六章技术报告/fig-3-4.png)

图3-4 预警状态

待处理和已处理对应 alert_record.status 的 PENDING、HANDLED。正常和未评估仅写测量表。系统按个人阈值判定。无个人配置时保留未评估状态。

## 报告发送与一致性

![图3-5 直接发送报告的交互时序](figures/颐脉ElderPulse-六章技术报告/fig-3-5.png)

图3-5 直接发送报告的交互时序

收件人必须是该老人或其当前有效绑定的家属。实时通知在事务提交后尝试推送，收件箱以持久化记录为准。老人可读发给本人的已发报告，家属读已发报告时须同时满足收件人匹配和绑定有效。当前负责医生可读该老人的已发报告，改派后原医生失去访问权。草稿另按作者和当前负责关系校验。

## 本期实现决定

A 负责聊天与报告草稿接口，C 负责对应桌面端交互，B 按下列规则验收。血压设备接入保留接口约定，供后续有设备时实现。沿用现有数据库结构。

### F05 人工录入与血压设备接口预留

- 老人、绑定家属和负责医生通过 POST /api/elders/{elderId}/records 分项登记收缩压和舒张压。系统校验人工来源、单位、访问权限及重复读数。
- 预留设备上报接口 `POST /api/devices/v1/blood-pressure`。预留请求字段为 `measurementId`（设备侧测量标识）、`systolic`、`diastolic` 和带时区偏移的 `measuredAt`。单位为 mmHg。设备身份、老人归属和来源由服务端根据设备认证与绑定确定。
- 接入后，同一次设备测量的两条明细共用服务端生成的 `batch_id`，分别判定阈值并一并写入。成功结果包含批次号和两条记录 ID，同一设备重复上报同一个 `measurementId` 时应返回原结果。设备认证、绑定、上报实现和批次行为纳入后续设备联调，本期交付接口约定。

### F09 聊天必须指定老人

- 会话由关联老人、负责医生和老人本人或绑定家属共同标识。保留 `GET/POST /api/conversations/{peerId}/messages`，必传查询参数 `elderId`。附件上传使用表单字段 `elderId`，下载使用查询参数 `elderId`，两者都沿用现有 `conversationId` 表示对方账号。缺少老人参数返回 400。
- 发送和读取历史时，同时校验医生当前负责该老人，另一方是老人本人或其当前有效绑定家属。查询按 `elder_user_id` 与双方账号筛选，发送写入 `chat_message.elder_user_id`。附件以同一老人和双方账号为访问范围。相同的医生、家属可为不同老人分别沟通。
- C 从选定老人进入聊天。解绑或改派后，原会话的发送、历史和附件都返回 403。按已保存的老人归属读取历史，归属缺失的旧数据先人工核对。

### F08 报告支持最小草稿流程

- 保留现有直接发送入口。新增 `GET/POST /api/elders/{elderId}/reports/drafts` 用于列出或新建草稿，`PUT /api/elders/{elderId}/reports/drafts/{reportId}` 用于保存修改，`POST /api/elders/{elderId}/reports/drafts/{reportId}/send` 用于发送。
- 草稿保存日期范围和建议，`receiver_id`、`summary` 和 `sent_at` 留空。日期沿用统计接口的半开区间，页面选含结束当天时传次日为结束值。草稿仅允许仍负责该老人的原作者查看、编辑和发送。保存草稿不发站内通知，收件箱只展示已发报告。
- 发送时提交 `recipientId`，再次校验医患关系与收件人绑定，要求建议非空，并按草稿时段生成各指标摘要。无数据返回 400 并保留草稿。同一事务将原草稿置为 SENT、记录收件人与发送时间、写入一条通知。已发送草稿再次提交返回 409，避免重复通知。

## 统计查询与数据约束

聊天路径指定对方账号，elderId 指定老人。通知仅返回本人未读项。负责医生调用 PATCH /api/elders/{elderId}/records/{id}/void，提交非空原因 reason（最多 200 字符）。用户调用 PATCH /api/notifications/read，提交 1 至 500 个通知编号 ids。服务端按账号限定更新范围，重复标记不产生额外变更。

报告发送调用 HealthRecordMapper.summarize，MySQL 按指标返回总和、样本数、异常数和未评估数。ReportServiceImpl 对非空分组计算均值并按 HALF_UP 保留两位小数。趋势仍使用 HealthServiceImpl.stats 查询明细。统计以 `health_record` 中的老人、指标和测量时间为筛选条件，仅统计 `voided_at` 为空的读数。聚合直接对历史异常标记计数。相关索引、表约束和初始化顺序见 [数据库设计](https://github.com/liujiang781/ElderPulse/blob/aafe767/docs/数据库设计-B.md)，统计查询见 [statistics.sql](https://github.com/liujiang781/ElderPulse/blob/17b25c5/sql/statistics.sql)。

## 数据结构设计

### 1. 数据库与约定

数据库名是 `elder_pulse`。数据库用 MySQL 8。字符集用 `utf8mb4`，排序规则用 `utf8mb4_unicode_ci`。所有表用 InnoDB 引擎。

命名规则如下。表名用小写英文加下划线。主键统一命名为 `表名缩写``_id`。外键列用 `xxx_user_id` 或 `xxx_id`。时间列用 `created_at`、`updated_at`、`measured_at` 这类名字。

单位由 `metric_dict` 定义。后端根据指标校验单位，并按同一单位写入 `health_record`。本期数据库中的业务时间以北京时间存为 DATETIME，接口接收带偏移量的 ISO 8601 时间并先换算。数据库连接会话时区应设为 `+08:00`，供默认时间字段使用。

状态字段用 `TINYINT` 或 `ENUM`。关系解除不删除行，只把 `status` 改为 0。这样能验证”解除关系后访问失效”，也保留历史痕迹。

密码字段存 BCrypt 加盐哈希。样例账号的密码是 `ElderPulse@2026`，仅用于课程演示。样例里的姓名、手机号、身份证号、健康数据全部是虚构值。

### 2. E-R 图

![图3-6 数据库物理 E-R 图](figures/图3-1_数据库ER图.png)

图3-6 数据库物理 E-R 图

图 3-6 按现有 DDL 绘制，列出 12 张表、主键、24 条外键和关键约束。家庭绑定和医患分配各使用一张关联表。老人账号至多对应一份健康档案，一条测量至多对应一条预警。图中同时标注了测量批次、聊天关联老人和草稿收件人约束。

### 3. 关系模式

下面用中文写关系模式。括号里是属性。每个关系都标出主键、候选键和外键。表名用英文标注。

**用户**（`sys_user`） 属性：用户ID，用户名，密码哈希，实名姓名，角色，手机号，身份证号，状态，创建时间，更新时间。 主键：用户ID。候选键：用户名。

**家庭绑定**（`family_binding`） 属性：绑定ID，家属用户ID，老人用户ID，状态，创建时间。 主键：绑定ID。候选键：（家属用户ID，老人用户ID）。 外键：家属用户ID → 用户.用户ID；老人用户ID → 用户.用户ID。

**医患分配**（`doctor_elder`） 属性：分配ID，医生用户ID，老人用户ID，状态，创建时间。 主键：分配ID。候选键：（医生用户ID，老人用户ID）。 外键：医生用户ID → 用户.用户ID；老人用户ID → 用户.用户ID。

**老人健康档案**（`elder_profile`） 属性：档案ID，老人用户ID，病史，过敏史，血型，身高，最近维护人，创建时间，更新时间。 主键：档案ID。候选键：老人用户ID。 外键：老人用户ID → 用户.用户ID；最近维护人 → 用户.用户ID。

**指标字典**（`metric_dict`） 属性：指标ID，指标编码，指标名称，单位，合法输入下限，合法输入上限，状态。 主键：指标ID。候选键：指标编码。

**健康数据记录**（`health_record`） 属性：记录ID，老人用户ID，指标ID，指标值，测量时间，测量批次，来源，录入人，是否异常，创建时间，作废时间，作废医生，作废原因。 主键：记录ID。 外键：老人用户ID → 用户.用户ID；指标ID → 指标字典.指标ID；录入人 → 用户.用户ID。

**阈值配置**（`threshold_config`） 属性：配置ID，老人用户ID，指标ID，下限，上限，设置人，创建时间，更新时间。 主键：配置ID。候选键：（老人用户ID，指标ID）。 外键：老人用户ID → 用户.用户ID；指标ID → 指标字典.指标ID；设置人 → 用户.用户ID。 约束：下限 ≤ 上限。下限与上限允许相等。

**预警记录**（`alert_record`） 属性：预警ID，记录ID，老人用户ID，指标ID，指标值，异常类型，处理状态，处理人，创建时间，处理时间。 主键：预警ID。候选键：记录ID。 外键：记录ID → 健康数据记录.记录ID；老人用户ID → 用户.用户ID；指标ID → 指标字典.指标ID；处理人 → 用户.用户ID。

**消息**（`chat_message`） 属性：消息ID，关联老人，发送人，接收人，消息类型，文字内容，附件引用，是否已读，创建时间。 主键：消息ID。 外键包括关联老人、发送人、接收人，均指向用户主键。

**健康建议报告**（`health_report`） 属性：报告ID，老人用户ID，医生用户ID，统计起始日期，统计结束日期，摘要，建议，收件人，状态，创建时间，发送时间。 主键：报告ID。 外键：老人用户ID → 用户.用户ID；医生用户ID → 用户.用户ID；收件人 → 用户.用户ID。 约束：统计起始日期 ≤ 统计结束日期。

**公告**（`announcement`） 属性：公告ID，标题，正文，发布人，状态，创建时间，更新时间。 主键：公告ID。 外键：发布人 → 用户.用户ID。

**站内通知**（`notification`） 属性：通知ID，接收用户ID，标题，内容，业务类型，业务对象ID，是否已读，创建时间。 主键：通知ID。 外键：接收用户ID → 用户.用户ID。

仅当前负责医生可作废误填的单项测量。系统保留原值、作废时间、医生和原因。作废记录退出明细、趋势、重复判定和新报告统计，关联预警及其通知不再显示。医生可按原测量时间补录，已发报告保持原样。

核心实体按职责拆表。`health_record.is_abnormal` 保存提交时的评估结果，`alert_record` 保存处置状态及触发快照。测量与预警写入应在同一事务中执行，避免评估标记与预警记录不一致。

### 4. 表清单

| 序号 | 表名 | 中文名 | 对应分析类 | 对应功能 | 用途 |
|----|----|----|----|----|----|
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

### 5. 字段明细

**sys_user**

| 字段 | 类型 | 约束 | 说明 |
|----|----|----|----|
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

**threshold_config**：`（``elder_user_id,`` ``metric_id``）` 唯一。CHECK 约束 `lower_limit <= upper_limit`。上下限允许相等。

**alert_record**：`record_id` 唯一，保证一条数据记录最多生成一条预警。`alert_type` 取 BELOW_LOWER 或 ABOVE_UPPER。`status` 取 PENDING 或 HANDLED。

**chat_message** 以关联老人及收发双方定位会话上下文。后端从持久化会话关系确定老人，按当前的医患分配和家庭绑定校验双方，再查询历史或下载附件。`attachment_url` 预留受鉴权的附件引用。种子库使用五条文字消息，跨机演示不依赖本地附件。图片和语音通过页面发送，后端保存附件并校验访问者。旧演示库可先备份，在选定演示库后执行 sql/repair-demo-chat.sql。该脚本只匹配固定账号、老人、消息编号、原媒体类型及空内容和空引用，保留已读状态。已有文件引用和新消息不受影响。

**health_report** 的 `period_start` 与 `period_end` 是含两端日期的业务区间。CHECK 约束检查日期顺序及发送必填字段。DRAFT 可暂缺收件人。SENT 必须填写收件人和发送时间，收件人范围由后端在发送时校验。

**announcement**：`status` 取 PUBLISHED 或 WITHDRAWN。撤下不改正文，只改状态。

**notification**：`biz_type` 取 ALERT、REPORT、ANNOUNCEMENT、MESSAGE。`biz_id` 指向对应业务对象。索引 `idx_user_read (user_id, is_read, created_at)` 支撑收件箱查询。

### 6. 视图、存储过程与触发器的取舍

本期不建视图，不写存储过程，不写触发器。原因和替代实现如下。

**视图** 适合固定投影。角色、对象归属和关系状态随请求变化，后端按会话和 `doctor_elder`、`family_binding` 限定查询范围，再由 MyBatis-Plus 执行。

**存储过程**：异常预警、时段统计和报告送达都包含业务判断。放进存储过程会让逻辑分散在数据库和后端两处，调试和单测都变难。替代实现是 Spring Boot 服务层方法，配 JUnit 单元测试。

**触发器**：`is_abnormal` 和 `alert_record` 需要按阈值判断，还要处理”未配置阈值”和”等于边界”等情形。触发器里的判断不容易写单测，也不容易记录失败原因。替代实现是健康数据提交接口在同一事务里完成比较、写 `is_abnormal`、写 `alert_record` 和写 `notification`。

**数据库账号授权**：应用只用一个数据库账号。该账号对 12 张表有 SELECT、INSERT、UPDATE 权限，不给 DROP 和 TRUNCATE。删除需求用 `status` 字段做逻辑失效，不用 DELETE。这样也满足计划里”不得提交真实密钥”的要求。

### 7. 样例数据与验收支撑

样例数据用两位老人、两位医生、一位家属和一位管理员，另加一个已停用账号。测试账号统一密码是 `ElderPulse@2026`。

| user_id | username      | 角色   | 说明                                     |
|---------|---------------|--------|------------------------------------------|
| 1       | doc_zhang     | DOCTOR | 张伟，负责王建国                         |
| 2       | doc_li        | DOCTOR | 李娜，负责赵秀兰；与王建国的关系已解除   |
| 3       | elder_wang    | ELDER  | 王建国                                   |
| 4       | elder_zhao    | ELDER  | 赵秀兰                                   |
| 5       | family_chen   | FAMILY | 陈晓，只绑定王建国；与赵秀兰的绑定已解除 |
| 6       | admin         | ADMIN  | 管理员                                   |
| 7       | disabled_demo | FAMILY | 已禁用，用来验证禁用账号无法登录         |

关系表里留了两条 `status=0` 的记录，用来验证”解除关系后访问失效”。`doc_li` 与 `elder_wang` 没有有效分配，用来验证”非负责医生不可查看或修改”。`family_chen` 与 `elder_zhao` 没有有效绑定，用来验证”家属仅看已绑定老人”。

样例数据覆盖计划第 5 节模块测试”健康指标预警”的六种情形。

| 情形 | 样例记录 | 期望结果 |
|----|----|----|
| 非法值 | metric_dict 的 input_min 与 input_max | 提交时拦截并提示 |
| 未配置 | 记录 9（舒张压）、记录 10（心率）、记录 13（血糖） | 不生成预警，按未配置规则处理 |
| 低于下限 | 记录 5，收缩压 85，下限 90 | 生成 BELOW_LOWER 预警 |
| 等于边界 | 记录 3，收缩压 140，上限 140 | 不生成预警 |
| 范围内 | 记录 1、2、6、7、11 | 不生成预警 |
| 高于上限 | 记录 4（141）、记录 8（血糖 7.6）、记录 12（150） | 生成 ABOVE_UPPER 预警 |

记录 3 的收缩压 140 恰好等于上限，记录 4 的 141 是刚越界。两条数据相邻日期，方便对照。

王建国的收缩压有 6 条记录：128、135、140、141、85、132。手算均值是 761 ÷ 6 = 126.83 mmHg。`health_report` 第 1 份报告的摘要里写了这个数值，供 F07 “用固定数据手算核对”使用。

13 条健康数据记录里，ELDER 有 5 条，FAMILY 有 3 条，DOCTOR 有 4 条，DEVICE 有 1 条。前三种是本期要用的三方录入，DEVICE 那条用来验证预留的来源字段。同一位老人按 `measured_at` 排序就能看到三方数据，支撑开工前 30 分钟的场景走查。

### 8. 与接口约定的关系

接口用 Authorization: Bearer 携带令牌。单机模式由 Sa-Token 在进程内维护会话，Redis 模式在实例间共享会话。老人编号对应 sys_user.user_id，档案主键为 profile_id。操作人从会话取得并写入 entered_by。数据库指标使用 SYS_BP、DIA_BP、GLU、HR 和 WEIGHT。

A 完成对象鉴权后，用 `statistics.sql` 中的两条预编译查询分别读取趋势和聚合。时间使用 `[start, end)`，趋势以时间和记录 ID 一起排序。聚合使用测量提交时的异常标记，均值保留两位小数，空集返回空趋势、0 条、均值 NULL、0 次异常。含 12 月 20 日至 25 日的查询将结束时间设为 26 日 00:00。

### 9. 运行顺序

在独立空库环境上依次导入 `sql/schema.sql`、`sql/seed.sql`，然后运行 `sql/statistics.sql` 和 `tests/database-check.sql`。导入与查询均使用 UTF-8。初始化脚本面向新库，种子数据作为一个事务导入并使用固定主键。已有演示库应先备份，再由数据负责人决定迁移或使用新的隔离实例。

### 10. Workbench 核对记录

在 MySQL Workbench 8.0 通过本机回环连接 MySQL 8.0.46 的只读样例副本。用 `information_schema` 核对 12 张表、24 条外键。结果网格显示 13 条测量、4 条预警、3 条未评估测量、2 条共用批次号的测量、5 条有关联老人的消息，以及 1 份无收件人的草稿。老人 3 的收缩压在 2026-12-20 至 2026-12-26 的半开区间内有 6 条，均值 126.83 mmHg，异常 2 次。

## 物理表字段清单

### sys_user（用户与角色）

| 字段 | 中文说明 | 类型和列约束 |
|----|----|----|
| user_id | 用户ID | BIGINT UNSIGNED NOT NULL AUTO_INCREMENT |
| username | 登录账号 | VARCHAR(50) NOT NULL |
| password_hash | 密码加盐哈希（BCrypt） | VARCHAR(100) NOT NULL |
| real_name | 实名姓名 | VARCHAR(50) NOT NULL |
| role | 角色 | ENUM(‘ADMIN’,‘DOCTOR’,‘ELDER’,‘FAMILY’) NOT NULL |
| phone | 手机号 | VARCHAR(20) DEFAULT NULL |
| id_card_no | 身份证号 | VARCHAR(30) DEFAULT NULL |
| status | 状态：1启用，0禁用 | TINYINT NOT NULL DEFAULT 1 |
| created_at | 创建时间 | DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP |
| updated_at | 更新时间 | DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP |

- PRIMARY KEY (user_id)
- UNIQUE KEY uk_username (username)
- KEY idx_role_status (role, status)

### family_binding（家属与老人的绑定关系）

| 字段 | 中文说明 | 类型和列约束 |
|----|----|----|
| binding_id | 绑定ID | BIGINT UNSIGNED NOT NULL AUTO_INCREMENT |
| family_user_id | 家属用户ID | BIGINT UNSIGNED NOT NULL |
| elder_user_id | 老人用户ID | BIGINT UNSIGNED NOT NULL |
| status | 状态：1有效，0已解除 | TINYINT NOT NULL DEFAULT 1 |
| created_at | 创建时间 | DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP |

- PRIMARY KEY (binding_id)
- UNIQUE KEY uk_family_elder (family_user_id, elder_user_id)
- KEY idx_elder (elder_user_id)
- CONSTRAINT fk_binding_family FOREIGN KEY (family_user_id) REFERENCES sys_user (user_id)
- CONSTRAINT fk_binding_elder FOREIGN KEY (elder_user_id) REFERENCES sys_user (user_id)

### doctor_elder（医生负责老人的分配关系）

| 字段 | 中文说明 | 类型和列约束 |
|----|----|----|
| assignment_id | 分配ID | BIGINT UNSIGNED NOT NULL AUTO_INCREMENT |
| doctor_user_id | 家庭医生用户ID | BIGINT UNSIGNED NOT NULL |
| elder_user_id | 老人用户ID | BIGINT UNSIGNED NOT NULL |
| status | 状态：1有效，0已解除 | TINYINT NOT NULL DEFAULT 1 |
| created_at | 创建时间 | DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP |

- PRIMARY KEY (assignment_id)
- UNIQUE KEY uk_doctor_elder (doctor_user_id, elder_user_id)
- KEY idx_elder (elder_user_id)
- CONSTRAINT fk_assign_doctor FOREIGN KEY (doctor_user_id) REFERENCES sys_user (user_id)
- CONSTRAINT fk_assign_elder FOREIGN KEY (elder_user_id) REFERENCES sys_user (user_id)

### elder_profile（老人基本健康档案）

| 字段 | 中文说明 | 类型和列约束 |
|----|----|----|
| profile_id | 档案ID | BIGINT UNSIGNED NOT NULL AUTO_INCREMENT |
| elder_user_id | 老人用户ID | BIGINT UNSIGNED NOT NULL |
| medical_history | 病史 | VARCHAR(500) DEFAULT NULL |
| allergy_history | 过敏史 | VARCHAR(500) DEFAULT NULL |
| blood_type | 血型 | VARCHAR(10) DEFAULT NULL |
| height_cm | 身高（cm） | DECIMAL(5,1) DEFAULT NULL |
| updated_by | 最近维护人 | BIGINT UNSIGNED DEFAULT NULL |
| created_at | 创建时间 | DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP |
| updated_at | 更新时间 | DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP |

- PRIMARY KEY (profile_id)
- UNIQUE KEY uk_elder (elder_user_id)
- CONSTRAINT fk_profile_elder FOREIGN KEY (elder_user_id) REFERENCES sys_user (user_id)
- CONSTRAINT fk_profile_updater FOREIGN KEY (updated_by) REFERENCES sys_user (user_id)

### metric_dict（健康指标与单位字典）

| 字段        | 中文说明           | 类型和列约束                            |
|-------------|--------------------|-----------------------------------------|
| metric_id   | 指标ID             | BIGINT UNSIGNED NOT NULL AUTO_INCREMENT |
| metric_code | 指标编码           | VARCHAR(30) NOT NULL                    |
| metric_name | 指标名称           | VARCHAR(50) NOT NULL                    |
| unit        | 单位               | VARCHAR(20) NOT NULL                    |
| input_min   | 合法输入下限       | DECIMAL(10,2) DEFAULT NULL              |
| input_max   | 合法输入上限       | DECIMAL(10,2) DEFAULT NULL              |
| status      | 状态：1启用，0停用 | TINYINT NOT NULL DEFAULT 1              |

- PRIMARY KEY (metric_id)
- UNIQUE KEY uk_metric_code (metric_code)

### health_record（多源健康数据记录）

| 字段 | 中文说明 | 类型和列约束 |
|----|----|----|
| record_id | 记录ID | BIGINT UNSIGNED NOT NULL AUTO_INCREMENT |
| elder_user_id | 老人用户ID | BIGINT UNSIGNED NOT NULL |
| metric_id | 指标ID | BIGINT UNSIGNED NOT NULL |
| metric_value | 指标值（单位见指标字典） | DECIMAL(10,2) NOT NULL |
| measured_at | 测量时间 | DATETIME NOT NULL |
| batch_id | 服务端生成的测量批次号 | CHAR(36) CHARACTER SET ascii COLLATE ascii_bin DEFAULT NULL |
| source | 来源 | ENUM(‘ELDER’,‘FAMILY’,‘DOCTOR’,‘DEVICE’) NOT NULL |
| entered_by | 录入人用户ID | BIGINT UNSIGNED NOT NULL |
| is_abnormal | 1异常，0正常，NULL未评估 | TINYINT DEFAULT NULL |
| created_at | 创建时间 | DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP |
| voided_at | 作废时间，空值表示有效 | DATETIME DEFAULT NULL |
| voided_by | 作废医生的用户编号 | BIGINT UNSIGNED DEFAULT NULL |
| void_reason | 作废原因 | VARCHAR(200) DEFAULT NULL |

- PRIMARY KEY (record_id)
- UNIQUE KEY uk_batch_metric (batch_id, metric_id)
- KEY idx_elder_metric_time (elder_user_id, metric_id, measured_at)
- KEY idx_measured_at (measured_at)
- CONSTRAINT fk_record_elder FOREIGN KEY (elder_user_id) REFERENCES sys_user (user_id)
- CONSTRAINT fk_record_metric FOREIGN KEY (metric_id) REFERENCES metric_dict (metric_id)
- CONSTRAINT fk_record_enter FOREIGN KEY (entered_by) REFERENCES sys_user (user_id)
- CONSTRAINT chk_record_abnormal CHECK (is_abnormal IN (0, 1))

### threshold_config（健康指标阈值配置）

| 字段 | 中文说明 | 类型和列约束 |
|----|----|----|
| config_id | 配置ID | BIGINT UNSIGNED NOT NULL AUTO_INCREMENT |
| elder_user_id | 老人用户ID | BIGINT UNSIGNED NOT NULL |
| metric_id | 指标ID | BIGINT UNSIGNED NOT NULL |
| lower_limit | 下限 | DECIMAL(10,2) NOT NULL |
| upper_limit | 上限 | DECIMAL(10,2) NOT NULL |
| set_by | 设置人（家庭医生） | BIGINT UNSIGNED NOT NULL |
| created_at | 创建时间 | DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP |
| updated_at | 更新时间 | DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP |

- PRIMARY KEY (config_id)
- UNIQUE KEY uk_elder_metric (elder_user_id, metric_id)
- CONSTRAINT fk_threshold_elder FOREIGN KEY (elder_user_id) REFERENCES sys_user (user_id)
- CONSTRAINT fk_threshold_metric FOREIGN KEY (metric_id) REFERENCES metric_dict (metric_id)
- CONSTRAINT fk_threshold_setter FOREIGN KEY (set_by) REFERENCES sys_user (user_id)
- CONSTRAINT chk_limit_order CHECK (lower_limit \<= upper_limit)

### alert_record（异常预警记录）

| 字段 | 中文说明 | 类型和列约束 |
|----|----|----|
| alert_id | 预警ID | BIGINT UNSIGNED NOT NULL AUTO_INCREMENT |
| record_id | 触发的数据记录ID | BIGINT UNSIGNED NOT NULL |
| elder_user_id | 老人用户ID | BIGINT UNSIGNED NOT NULL |
| metric_id | 指标ID | BIGINT UNSIGNED NOT NULL |
| metric_value | 触发时的指标值 | DECIMAL(10,2) NOT NULL |
| alert_type | 异常类型 | ENUM(‘BELOW_LOWER’,‘ABOVE_UPPER’) NOT NULL |
| status | 处理状态 | ENUM(‘PENDING’,‘HANDLED’) NOT NULL DEFAULT ‘PENDING’ |
| handled_by | 处理人 | BIGINT UNSIGNED DEFAULT NULL |
| created_at | 创建时间 | DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP |
| handled_at | 处理时间 | DATETIME DEFAULT NULL |

- PRIMARY KEY (alert_id)
- UNIQUE KEY uk_record (record_id)
- KEY idx_elder_status (elder_user_id, status)
- CONSTRAINT fk_alert_record FOREIGN KEY (record_id) REFERENCES health_record (record_id)
- CONSTRAINT fk_alert_elder FOREIGN KEY (elder_user_id) REFERENCES sys_user (user_id)
- CONSTRAINT fk_alert_metric FOREIGN KEY (metric_id) REFERENCES metric_dict (metric_id)
- CONSTRAINT fk_alert_handler FOREIGN KEY (handled_by) REFERENCES sys_user (user_id)

### chat_message（医患沟通消息）

| 字段 | 中文说明 | 类型和列约束 |
|----|----|----|
| message_id | 消息ID | BIGINT UNSIGNED NOT NULL AUTO_INCREMENT |
| elder_user_id | 会话关联的老人用户ID | BIGINT UNSIGNED NOT NULL |
| sender_id | 发送人用户ID | BIGINT UNSIGNED NOT NULL |
| receiver_id | 接收人用户ID | BIGINT UNSIGNED NOT NULL |
| content_type | 消息类型 | ENUM(‘TEXT’,‘IMAGE’,‘VOICE’) NOT NULL DEFAULT ‘TEXT’ |
| content | 文字内容 | TEXT DEFAULT NULL |
| attachment_url | 附件地址 | VARCHAR(255) DEFAULT NULL |
| is_read | 是否已读：1是，0否 | TINYINT NOT NULL DEFAULT 0 |
| created_at | 创建时间 | DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP |

- PRIMARY KEY (message_id)
- KEY idx_pair_time (elder_user_id, sender_id, receiver_id, created_at, message_id)
- KEY idx_receiver (receiver_id, is_read)
- CONSTRAINT fk_msg_elder FOREIGN KEY (elder_user_id) REFERENCES sys_user (user_id)
- CONSTRAINT fk_msg_sender FOREIGN KEY (sender_id) REFERENCES sys_user (user_id)
- CONSTRAINT fk_msg_receiver FOREIGN KEY (receiver_id) REFERENCES sys_user (user_id)

### health_report（健康建议报告）

| 字段 | 中文说明 | 类型和列约束 |
|----|----|----|
| report_id | 报告ID | BIGINT UNSIGNED NOT NULL AUTO_INCREMENT |
| elder_user_id | 老人用户ID | BIGINT UNSIGNED NOT NULL |
| doctor_user_id | 生成报告的医生ID | BIGINT UNSIGNED NOT NULL |
| period_start | 统计起始日期 | DATE NOT NULL |
| period_end | 统计结束日期 | DATE NOT NULL |
| summary | 时段摘要 | VARCHAR(1000) DEFAULT NULL |
| suggestion | 健康建议 | VARCHAR(2000) DEFAULT NULL |
| receiver_id | 收件人（老人或有效绑定家属），草稿可暂缺 | BIGINT UNSIGNED DEFAULT NULL |
| status | 状态 | ENUM(‘DRAFT’,‘SENT’) NOT NULL DEFAULT ‘DRAFT’ |
| created_at | 创建时间 | DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP |
| sent_at | 发送时间 | DATETIME DEFAULT NULL |

- PRIMARY KEY (report_id)
- KEY idx_elder_period (elder_user_id, period_start, period_end)
- KEY idx_receiver (receiver_id)
- CONSTRAINT fk_report_elder FOREIGN KEY (elder_user_id) REFERENCES sys_user (user_id)
- CONSTRAINT fk_report_doctor FOREIGN KEY (doctor_user_id) REFERENCES sys_user (user_id)
- CONSTRAINT fk_report_receiver FOREIGN KEY (receiver_id) REFERENCES sys_user (user_id)
- CONSTRAINT chk_period CHECK (period_start \<= period_end)
- CONSTRAINT chk_report_send CHECK（详见 schema.sql）

### announcement（健康知识与通知公告）

| 字段 | 中文说明 | 类型和列约束 |
|----|----|----|
| announcement_id | 公告ID | BIGINT UNSIGNED NOT NULL AUTO_INCREMENT |
| title | 标题 | VARCHAR(100) NOT NULL |
| content | 正文 | TEXT NOT NULL |
| publisher_id | 发布人（管理员） | BIGINT UNSIGNED NOT NULL |
| status | 状态 | ENUM(‘PUBLISHED’,‘WITHDRAWN’) NOT NULL DEFAULT ‘PUBLISHED’ |
| created_at | 创建时间 | DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP |
| updated_at | 更新时间 | DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP |

- PRIMARY KEY (announcement_id)
- KEY idx_status_time (status, created_at)
- CONSTRAINT fk_announce_publisher FOREIGN KEY (publisher_id) REFERENCES sys_user (user_id)

### notification（站内通知）

| 字段 | 中文说明 | 类型和列约束 |
|----|----|----|
| notification_id | 通知ID | BIGINT UNSIGNED NOT NULL AUTO_INCREMENT |
| user_id | 接收用户ID | BIGINT UNSIGNED NOT NULL |
| title | 标题 | VARCHAR(100) NOT NULL |
| content | 内容 | VARCHAR(500) DEFAULT NULL |
| biz_type | 业务类型 | ENUM(‘ALERT’,‘REPORT’,‘ANNOUNCEMENT’,‘MESSAGE’) NOT NULL |
| biz_id | 业务对象ID | BIGINT UNSIGNED DEFAULT NULL |
| is_read | 是否已读：1是，0否 | TINYINT NOT NULL DEFAULT 0 |
| created_at | 创建时间 | DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP |

- PRIMARY KEY (notification_id)
- KEY idx_user_read (user_id, is_read, created_at)
- CONSTRAINT fk_notify_user FOREIGN KEY (user_id) REFERENCES sys_user (user_id)

# 第四章 系统实现及部署报告

## 当前实现与运行记录

| 模块 | 当前实现 | 可复核证据 |
|----|----|----|
| 后端演示 | 固定三来源记录与指标规则预览 | DemoController、PreviewController |
| 会话与基础组件 | Sa-Token 会话、MyBatis-Plus、报告草稿、防重复发送、会话与附件按老人隔离、WebSocket 刷新提醒 | AccessGuard、HealthServiceImpl、ReportServiceImpl、MessageServiceImpl |
| 前端 | 四角色桌面页面、HTTP 接口与 WebSocket 提示 | b313aa4 桌面复验和 21eca9e 联合回归 |
| 数据及样本 | 12 张表、7 个账号、13 条测量、统计 SQL 与样本核对 | sql/schema.sql、sql/seed.sql、sql/statistics.sql、tests/database-check.sql |

## 核心规则与界面

预览端点用 HealthRules.evaluate 比较 BigDecimal。服务优先取个人阈值，随后取默认阈值。无可用范围时标为未评估。重复检查限定同一老人、同一指标，预览使用前后 60 秒。存在数值冲突时给出冲突标记。

    Range range = personal != null ? personal : fallback;
    if (range == null) return Alert.UNASSESSED;
    if (value.compareTo(range.lower()) < 0) return Alert.LOW;
    if (value.compareTo(range.upper()) > 0) return Alert.HIGH;
    return Alert.NORMAL;

管理员关系页通过 GET /api/elders 查询在用老人，目录只返回老人编号和显示名。管理员仍无权读取健康档案。四角色桌面复验见第五章第 15 节。

## 四角色桌面操作

管理员通过老人目录维护关系，老人手工录入测量，医生查看趋势后选择有效联系人。报告页和聊天页按当前老人查询名单，向服务端提交内部编号。以下均为真实后端与虚构样例库的 Edge 截图。

![图4-1 管理员核对王建国的有效关系](figures/颐脉ElderPulse-六章技术报告/fig-4-1.png)

图4-1 管理员核对王建国的有效关系

![图4-2 老人查看测量历史](figures/颐脉ElderPulse-六章技术报告/fig-4-2.png)

图4-2 老人查看测量历史

![图4-3 医生按姓名和角色选择报告收件人](figures/颐脉ElderPulse-六章技术报告/fig-4-3.png)

图4-3 医生按姓名和角色选择报告收件人

![图4-4 家属进入负责医生的会话](figures/颐脉ElderPulse-六章技术报告/fig-4-4.png)

图4-4 家属进入负责医生的会话

## 桌面端的操作与授权

图4-1 至图4-4 来自 B 在 b313aa4 的复验。图4-5 和图4-6 取自 C 的 d19d082 交付包。前端 routes.js 按角色过滤菜单并用 resolve 检查直接访问的路径。后端对每次请求重新校验对象权限。

医生先选老人，再从授权范围中点选一位收件人。保存草稿后仍可续写，正式发送后由指定收件人查看。

![图4-5 医生选中家属陈晓作为收件人](figures/颐脉ElderPulse-六章技术报告/fig-4-5.png)

图4-5 医生选中家属陈晓作为收件人

进入医患沟通后，点击姓名打开会话。若列表为空，先核对老人和登录身份，再由管理员检查关系。录制语音需要浏览器授权。

![图4-6 王建国名下的授权联系人](figures/颐脉ElderPulse-六章技术报告/fig-4-6.png)

图4-6 王建国名下的授权联系人

## 测量写入与异常恢复

写入请求先按老人编号排队，再进入事务。测量、绑定和解绑使用同一老人行锁。服务一次查询授权关系、指标配置和前后各 60 秒的读数极值。RecordContext 依据极值区分重复和冲突。

测量、预警与站内通知在同一事务提交，提交后才发 WebSocket 提示。直接发送报告失败时事务回滚，不自动创建草稿。附件通过校验后先写临时文件，成功后移动到 UUID 文件名，失败时清理临时文件。

## 本地部署与数据复现

在独立 MySQL 8 实例依次执行 schema.sql、seed.sql，再运行 statistics.sql 和 database-check.sql，导入使用 UTF-8。后端使用 JDK 17 和 Maven。dev,demo 运行独立演示，dev,mysql 连接本地数据库并启用业务接口。HTTP 负责读写和重连补查，WebSocket 在事务提交后仅发送更新事件名。草稿、未评估状态及会话隔离的实测结果见第五章。需要 Redis 时按后端接入说明配置独立实例，启用 mysql,redis。性能基线使用 mysql。生产环境将 /api 和 /ws/notifications 代理到业务服务。管理端口单独部署，通过追踪标识关联请求与日志。跨实例访问附件需要共享存储，Redis 仅传递提示。

## 版本管理与质量验证

团队通过 feature/system、qiren、feature/frontend-c 协作。主分支 17b25c5 的 Maven 质量构建通过，JaCoCo 0.8.13 记录行与分支覆盖率，前端通过 Node.js 自动化测试。

# 第五章 系统测试报告

2026 年 12 月 31 日，梁雯惠在主分支 17b25c5 上独立复测。后端 39/39、前端 9/9、业务 HTTP 6/6、演示 HTTP 11/11、数据库检查 10/10。第 18、19 节汇总正式配置与交付版本的结果。

## 1. 策略与复现

- 用边界值和基本路径检查预警规则，用等价类划分覆盖九个业务模块。固定种子用同一老人三来源以及第二位老人隔离数据，权限测试采用已授权、未授权、已解除三类关系。
- 在空的独立 MySQL 实例依次运行 `sql/schema.sql`、`sql/seed.sql`、`sql/statistics.sql`、`tests/database-check.sql`。数据库检查输出的十项 `ok` 均应为 1。采用导入样本复核约束和计算结果。
- JDBC 验证使用 MySQL Connector/J 的服务端预编译参数，执行同一份趋势和汇总 SQL。将北京时间和 UTC 输入统一换算后绑定，在一个只读事务中查询。复现时设置 `ELDERPULSE_TEST_JDBC_URL`（演示库地址，参数加 `useServerPrepStmts=true`）、`ELDERPULSE_TEST_DB_USER`、`ELDERPULSE_TEST_DB_PASSWORD`，在仓库根执行 `java -cp <Connector/J ``的`` JAR> tests/StatisticsJdbcCheck.java`。四组样本结果见第 4 节。
- 演示模式使用 dev,demo。业务模式设置 ELDERPULSE_TEST_URL、ELDERPULSE_TEST_MODE=business 和 ELDERPULSE_TEST_PASSWORD，执行 node --test tests/api-acceptance.test.mjs。默认只读。仅在隔离库设置 ELDERPULSE_TEST_WRITE=true，额外验证公告发布、编辑、撤下与权限。
- 使用 `ELDERPULSE_TEST_MYSQL=true` 和隔离库连接运行 `MysqlWorkflowTest`。当前 mysql profile 按数据库连接参数启用数据源，复测未覆盖自动配置排除项。

## 2. 功能测试记录

本节以 2026 年 12 月 29 日的 88ab954 回归为基础。F03 纳入 12 月 30 日成果包复测，其他项沿用对应版本的运行记录。

| 编号 | 功能和输入 | 期望 | 已观察结果 | 业务验收 |
|----|----|----|----|----|
| F01 | 四角色有效账号、停用账号、缺失令牌 | 有效账号返回角色，禁用账号及匿名业务请求被拒 | 登录和角色识别通过，停用和退出后访问被拒 | 已测路径通过 |
| F02 | 医生、家属按老人访问，解除关系后复用原会话 | 查询受当前关系约束，解除后原会话立即失效 | HTTP 验证访问范围，集成用例验证解绑、重绑及改派 | 已测路径通过 |
| F03 | 管理员发布、编辑、撤下公告，老人尝试修改和删除 | 老人可见新标题，撤下后不可见，越权操作返回 403 | 管理员操作成功，老人列表同步更新，两次越权均返回 403 | 通过 |
| F04 | 本人读取，负责医生更新档案，非负责医生读写 | 按归属、角色和负责关系授权 | 本人和负责医生读取、医生更新、非负责医生访问拒绝通过 | 已测路径通过 |
| F05 | 授权录入、追加伪造来源、分页、疑似重复 | 服务端确定来源，分页限制在授权对象，疑似重复返回 409 | 家属录入标为 FAMILY，分页与重复检测通过。设备上报接口仅预留 | 单项路径通过 |
| F06 | 见第 3 节，另测阈值更新、异常落库与处置 | 区分预警和正常，越界生成记录及通知 | 演示 HTTP 11 项通过，集成验证预警、通知和重复处理拦截 | 已测路径通过 |
| F07 | SYS_BP 三个时段及包含未评估值的 DIA_BP | 返回正确点数、均值、异常次数及未评估状态 | SYS_BP 三个区间通过，固定样本为 6 条、126.83 mmHg、异常 2 次。DIA_BP 可查，未评估点保持 null 并计入均值 | 已测路径通过 |
| F08 | 直接发送、草稿创建和编辑、改派、并发发送 | 草稿限当前负责的原作者，发送才通知，有效收件人可查收 | 多指标报告发送通过。并发发送同一草稿返回 200 和 409 各一次，只有一条 REPORT 通知 | 已测路径通过 |
| F09 | 同医生与家属在两位老人的会话中收发，跨老人访问附件，解绑后读取 | 会话及附件按老人隔离，当前关系失效后拒绝访问 | 文本和图片可发送，两组历史隔离。缺少 elderId 返回 400，跨老人读附件返回 404，解绑后拒绝访问 | 已测路径通过 |

## 3. 健康指标预警基本路径

图 5-1 从 A 的 `PreviewController`、`Measurement` 和 `HealthRules.evaluate` 提取。节点 2 是 HTTP 参数校验。节点 3 先选个人阈值，再选默认阈值。预警和通知落库属于业务集成验收。

![图5-1 健康指标预警基本路径](figures/颐脉ElderPulse-六章技术报告/fig-5-1.png)

图5-1 健康指标预警基本路径

| 编号 | 节点序列 | 输入 | 期望 | 已有实测 |
|----|----|----|----|----|
| P01 | 1→2→4→11 | 收缩压 0 | HTTP 400 | 通过，HTTP 400 |
| P02 | 1→2→3→5→11 | 100，个人和默认阈值均缺席 | UNASSESSED | 通过，UNASSESSED |
| P03 | 1→2→3→6→7→11 | 89.99，范围 90–140 | LOW | 通过，LOW |
| P04 | 1→2→3→6→8→10→11 | 90 或 140，范围 90–140，另测 100 落在 100–100 | NORMAL | 三种输入均通过，NORMAL |
| P05 | 1→2→3→6→8→10→11 | 100，范围 90–140 | NORMAL | 通过，NORMAL |
| P06 | 1→2→3→6→8→9→11 | 140.01，范围 90–140 | HIGH | 通过，HIGH |
| P07 | 1→2→3→6→8→9→11 | 140.01，仅默认范围 90–140 | HIGH | 通过，HIGH |
| P08 | 1→2→3→6→8→10→11 | 140.01，个人范围 90–150，默认 90–140 | NORMAL | 通过，NORMAL |

## 4. 性能和安全基础测试

在 MySQL 8.0.46 上用 Connector/J 实际绑定 SQL，数据量为种子库 13 条，结果如下。

| 老人 | 输入区间 | 趋势点数 | 均值（mmHg） | 异常次数 |
|----|----|---:|---:|---:|
| 3 | 12 月 20 日 00:00 至 26 日 00:00，北京时间 | 6 | 126.83 | 2 |
| 3 | 12 月 22 日 16:00 至 24 日 16:00，UTC | 2 | 113.00 | 2 |
| 3 | 12 月 26 日 00:00 至 27 日 00:00，北京时间 | 0 | NULL | 0 |
| 4 | 12 月 20 日 00:00 至 26 日 00:00，北京时间 | 2 | 144.00 | 1 |

| 项目 | 执行口径与记录要求 | 本次 |
|----|----|----|
| 性能基线 | 在独立实例用 50、100 并发测档案、趋势、记录提交，记录均值、P90、吞吐、错误率 | 基线见第 9 节，优化后复测见第 11 节 |
| 一致性 | 并发测重复确认，核对成功数、测量、预警及通知 | 同一草稿双请求防重通过，600 次独立测量提交及 5 次预热的数据、预警、通知均一致 |
| 认证与存储 | 样例账号的 BCrypt 校验，业务接口登出、停用和匿名请求检查 | 样例密码匹配 7/7，HTTP 与集成实测通过 |
| 对象越权 | 非负责医生、已解绑家属和非会话成员访问 | 档案、统计、解绑、改派及跨老人附件隔离均已验证后端路径 |
| 敏感信息 | 核对用户列表和错误响应 | 集成测试确认用户列表不返回 passwordHash |

## 5. 缺陷与历史测试基线

| 编号 | 旧版发现 | 当前结论 |
|----|----|----|
| B-01 | 旧表未记录血压批次；未配置阈值与正常共用 0 | 已补批次与三态标记。DB06、DB07 复测通过 |
| B-02 | 医生与家属的消息缺老人上下文；报告草稿要求预选收件人 | 已补老人外键并限定发送字段。DB09、DB10 复测通过 |
| B-03 | 会话、指标编码、附件路径和日期边界在早期文档与个人分支间有差异 | 后端与接口说明已同步，A 的桌面联调见第 12 节 |
| BE-01 | `8eabf96` 在 mysql 环境排除数据源自动配置，默认启动时找不到 UserMapper | 已修复。B 在 `88ab954` 启用 MySQL 后完成启动和接口访问 |
| BE-02 | `8eabf96` 将可空 `is_abnormal` 解包为 `boolean`，DIA_BP 趋势与全指标报告返回 500 | 已修复。B 验证未评估保持 null，计入条数和均值，全指标报告可发送 |
| BE-03 | `8eabf96` 未写 `chat_message.elder_user_id`，发文字返回 500，MySQL 错误 1364 | 已修复。B 验证两位老人的会话与附件隔离，缺少 elderId 返回 400 |

### 2026-12-28 的 B 历史基线

历史版本为 main `fcc55ad`（后端 `8eabf96`、样例 `04f0514`）。环境为 Windows、JDK 21、MySQL 8.0.46、Node 24。普通 Maven 构建通过 11 项，6 项 MySQL 集成按条件跳过。启用集成测试时，默认配置下 6 项均因数据源未启用而初始化失败。临时清空排除项后，MySQL 集成 5/6 通过，失败用例为全指标报告发送，HTTP 500。演示 HTTP 11/11、只读业务 HTTP 4/4、数据库检查 10/10 和 JDBC 参数化统计 4/4 通过。C 分支 `74938da` 的 4 项原型测试也属于历史证据。

复测记录按提交版本、运行配置与数据库样例分别归档。

## 6. 后端缺陷复测（2026-12-28）

复测版本 [02651b6](https://github.com/liujiang781/ElderPulse/commit/02651b6)，基于主分支 5d03763。以下是 A 的开发复测。B 的独立复测见第 8 节。

环境为 Windows、JDK 17.0.18、Maven 3.9.14、MySQL 9.6.0 隔离实例、Node 24.22.1。使用仓库 schema.sql 和 seed.sql 初始化，启用 mysql 时未覆盖数据源排除项。后端构建成功，Maven 21 项通过（含 10 项 MySQL 集成测试），失败、错误和跳过均为 0。另对打包后的服务执行演示 HTTP 11 项、业务只读 HTTP 4 项，全部通过。

| 缺陷或场景 | 复测方法 | 实际结果 |
|----|----|----|
| BE-01 数据源 | 分别以 dev,demo 和 dev,mysql 启动 JAR | 两种配置均可启动，业务模式可登录并查询真实测试库 |
| BE-02 未评估 | 对未配置阈值的舒张压录入 78，合并样本 82 查询趋势，再省略指标发送报告 | 两个点均为 null，均值 80，异常 0 次。多指标报告发送成功，并单列未评估数量 |
| BE-03 会话归属 | 同一医生和家属分别在老人 3 与 4 的会话发送图片和文字 | 两组历史隔离。缺少 elderId 返回 400，跨老人读取附件返回 404，解绑后请求被拒绝 |
| F08 草稿 | 新建、编辑、无数据发送、改派、发送及重发 | 草稿无通知，无数据返回 400 且保留草稿，改派后原医生不能编辑，新医生看不到原草稿。成功后重发返回 409 |
| F08 同时发送 | 两个并发 HTTP 请求提交同一草稿，检查收件人的 WebSocket 与数据库 | HTTP 200 和 409 各一次，收件端先收到 READY，再收到 REPORT，关联通知仅 1 条 |

### B 的复测步骤

1.  在独立的空库中执行 [建表脚本](https://github.com/liujiang781/ElderPulse/blob/17b25c5/sql/schema.sql) 和 [样例脚本](https://github.com/liujiang781/ElderPulse/blob/17b25c5/sql/seed.sql)。按[接入说明](https://github.com/liujiang781/ElderPulse/blob/aafe767/docs/后端接入说明.md)设置数据库变量和 ELDERPULSE_TEST_MYSQL=true，执行 `mvn -f backend/pom.xml package`，核对 `backend/target/surefire-reports` 的实际执行数和结果。
2.  以 `dev,demo` 启动打包服务。设置 ELDERPULSE_TEST_URL 为实际服务地址，ELDERPULSE_TEST_MODE 为 demo，运行 `node --test tests/api-acceptance.test.mjs`。停止服务后以 `dev,mysql` 启动，模式改为 business，使用本地环境变量 ELDERPULSE_TEST_PASSWORD 提供样例密码，再执行一次。
3.  用家属 5 的令牌连接 /ws/notifications。医生 1 为老人 3 新建一份建议非空的草稿，日期用 \[2026-12-20, 2026-12-26)。同时对同一草稿发起两次发送，收件人均为 5。按 notification 表中的 biz_type=REPORT、biz_id=该报告编号及 user_id=5 核对通知数。请求示例见[接口约定](https://github.com/liujiang781/ElderPulse/blob/aafe767/docs/接口约定.md)。
4.  记录复测版本、数据库版本、日期、实测结果及异常。两次并发发送只验证防重复逻辑。后续并发、覆盖率及桌面证据见第 9 至 12 节。

## 7. A 对照新版用例图补测（2026-12-29）

本地工作区以 48320a8 为基础，对照 B 的 244538d。按数据库复现说明在独立 MySQL 9.6 实例导入样例，DB01–DB10 均返回 1。未临时覆盖数据源排除项。Maven 打包成功，22 项通过，其中 MySQL 集成 11 项，失败、错误和跳过均为 0。

新增用例 `elderAndBoundFamilyCanReadArchiveAndTrendsButCannotEditArchive` 复用登录令牌。老人 3 和家属 5 均可查看老人 3 的档案与趋势，收缩压 6 条、均值 126.83、异常 2 次。两人查询老人 4 的趋势或修改老人 3 档案均返回 403。解除 F-1 后家属查询老人 3 的档案与趋势均返回 403，老人本人仍返回 200。事务结束回滚，未改动共享数据。

## 8. B 对 main 的独立复测（2026-12-29）

在 `88ab954` 用仓库 SQL 初始化新的 MySQL 8.0.46 实例，使用 JDK 21 和 Node 24。使用 MySQL profile 且未清空数据源排除项，真实 HTTP 服务可启动。A 第 7 节的补测方法没有出现在该提交的 `MysqlWorkflowTest` 中，其本地 22/22 单独保留。

| 核对项 | B 实测结果 |
|----|----|
| 数据库样本 | DB01–DB10 全部通过 |
| Maven 打包含集成 | 21/21 通过，其中 MySQL 10/10，失败、错误及跳过均为 0 |
| 本地 HTTP | 演示 11/11，业务只读 4/4 |
| 同一草稿同时发送两次 | HTTP 200 和 409 各一次 |
| 实时通知和持久化 | 家属 WebSocket 收到 READY 后收到 REPORT，MySQL 中该报告对该收件人的通知只有 1 条 |

本轮独立复测之后执行的性能基线见第 9 节。后续覆盖率、桌面与断线补查记录见第 10 至 12 节。

## 9. HTTP 性能基线与优化顺序（2026-12-29）

在 `aa9e78f` 上构建并启用 MySQL 集成测试，Maven 21/21 通过。环境为本地 Windows、28 个逻辑处理器、JDK 21、Node 24、MySQL 8.0.46。数据库、后端与客户端运行在同一台电脑，数据从 13 条固定测量开始。Node 使用一个医生会话对老人 3 发起请求。每个端点预热 5 次，50 或 100 个任务并行，每个任务依次发 4 个请求。下表的吞吐是每秒成功请求数。

| 接口 | 并发任务 | 请求数 | 平均（ms） | P90（ms） | 最大（ms） | 成功请求／秒 | 错误率 |
|------|---------:|-------:|-----------:|----------:|-----------:|-------------:|-------:|
| 档案 |       50 |    200 |         33 |        43 |         55 |       1401.5 |     0% |
| 趋势 |       50 |    200 |         34 |        46 |         65 |       1306.3 |     0% |
| 写入 |       50 |    200 |        321 |       428 |        601 |        138.2 |     0% |
| 档案 |      100 |    400 |         36 |        52 |         56 |       2642.1 |     0% |
| 趋势 |      100 |    400 |         39 |        46 |         57 |       2470.1 |     0% |
| 写入 |      100 |    400 |        493 |       627 |        971 |        178.4 |     0% |

本机共发送 1800 个计时请求。包含预热后，测量、预警与该负责医生的通知各有 605 条。趋势请求查询固定的 6 个点。写入使用同一老人、独立测量时刻，结果反映小样本及单老人写入的本机基线。独立账号复测见第 11 节。该基线未测页面渲染、大数据量和远程网络。

### 复现

在全新隔离库导入样例，启动 MySQL profile，设置 `ELDERPULSE_TEST_URL` 和 `ELDERPULSE_TEST_PASSWORD` 后，执行 `node tests/api-performance.mjs`。脚本会向样例库写入测量。每次复测使用新导入的样例库。脚本退出前核对压力时段的测量条数和异常数。预警与通知按记录 ID 在 MySQL 中复核。

### 性能基线与技术决策

1.  测量写入按老人加锁，测量、预警和通知在同一事务中提交。第 10 至 11 节对照优化后的性能与数据一致性。
2.  Redis 模式共享登录会话，仅缓存公共指标字典。第 18 节记录双实例验证结果。
3.  业务数据由 HTTP 读写，WebSocket 发送更新提示。系统采用模块化单体架构。

## 10. B 独立回归与白盒测试（b3de071）

Windows、JDK 21（编译目标 17）、MySQL 8.0.46、Redis 5.0.14.1、Node 24。仅使用本机隔离实例。导入 schema.sql 和 seed.sql，按[后端接入说明](https://github.com/liujiang781/ElderPulse/blob/aafe767/docs/后端接入说明.md)配置数据源和独立 Redis，设置 ELDERPULSE_TEST_MYSQL、ELDERPULSE_TEST_REDIS 均为 true，执行 `mvn -f backend/pom.xml verify`。从 backend/target/site/jacoco/jacoco.xml 读取总计数，HTML 明细在同目录的 index.html。

| 范围 | 断言与实测 | 结果 |
|----|----|----|
| Maven | MySQL 13 项，Redis 2 项，其他 12 项 | 27/27，失败、错误、跳过均为 0 |
| 真实 HTTP | dev,demo 运行预览用例，dev,mysql 运行只读业务用例 | 11/11、4/4 |
| 事务与权限 | 通知写入后注入异常，测量、预警、通知三表计数不变。管理员可查老人目录及关系，读取档案仍返回 403 | 通过 |
| Redis 会话及限流 | 校验 Redis 会话实现，退出后访问返回 401。测试窗口内登录上限为 2，测量与消息各为 1，跨令牌计数，超限返回 429，登录响应含 Retry-After | 通过 |
| 公共指标缓存 | SYS_BP 有过期时间，命中不续期，单位与数值类型保持，删除后回源重建 | 通过 |

### 测量去重的独立路径

RecordContext.match 对同一老人、同一指标前后 60 秒内的值取极值。依次判断最小值为空、最小值等于输入、最大值等于输入。按短路求值有 3 个判定点，圈复杂度为 4。固定输入 141，RecordContextTest 逐条断言下列路径。

| 窗口值      | 实际执行的判定             | 期望与实测                   |
|-------------|----------------------------|------------------------------|
| 空          | 无最小值                   | NEW，允许新建                |
| 140、141    | 最小值不同，跳过最大值比较 | CONFLICT，冲突               |
| 141、142    | 最小值相同，最大值不同     | CONFLICT，冲突               |
| 141.00、141 | 两个极值均数值相等         | POSSIBLE_DUPLICATE，疑似重复 |

另测 140、141、142 共存时冲突优先。MySQL 用例验证前后 60 秒含端点，61 秒放行，显式确认后可保存冲突值。RecordContext 全类覆盖 8/8 个分支，含范围判断。HealthServiceImpl 和 ReportServiceImpl 分别覆盖 94/96 行和 76/77 行。

JaCoCo 0.8.13 在本机工作区及从 b3de071 导出的干净源码上各执行一次，两轮均为 27/27，覆盖 581/661 行（87.9%）、183/260 个分支（70.4%）。A 的 JDK 17 记录为 574/662 行（86.7%）、183/260 个分支（70.4%）。两组行计数分别按各自构建记录报告。

## 11. B 的性能与并发复测（b3de071）

### 单医生对同一老人写入

按第 9 节在同一台电脑重新导入 13 条测量，启用 mysql，关闭 Redis。每个接口预热 5 次，计时阶段共 1800 次请求，失败 0 次。下表时间单位为毫秒，吞吐为每秒成功请求数。

| 接口 | 并发 | 请求数 | 均值 | P90 | 最大 |   吞吐 |
|------|-----:|-------:|-----:|----:|-----:|-------:|
| 档案 |   50 |    200 |   34 |  49 |   59 | 1331.6 |
| 趋势 |   50 |    200 |   35 |  52 |   70 | 1347.9 |
| 写入 |   50 |    200 |  290 | 363 |  467 |  154.1 |
| 档案 |  100 |    400 |   43 |  63 |   82 | 2259.0 |
| 趋势 |  100 |    400 |   41 |  59 |   81 | 2241.4 |
| 写入 |  100 |    400 |  423 | 501 |  777 |  208.5 |

与第 9 节的 aa9e78f 相比，50 并发写入 P90 从 428 降至 363 毫秒，100 并发从 627 降至 501 毫秒。100 并发档案和趋势均值从 36、39 升至 43、41 毫秒。按测量 ID、预警 ID 和 ALERT 通知关联核对，含预热共 605 条异常测量、605 条预警、605 条通知，各 ID 去重后数量一致。

同一老人写入会竞争行锁。分版本测试采用相同样例和并发档位，正式配置的复测数据见第 18 节。

### 独立账号并发与跨角色冲突

另建空库，按顺序导入 schema.sql、seed.sql 和 tests/load-fixtures.sql，后者在目标库执行。保持 mysql 单配置，沿用第 9 节两个环境变量，执行 `node tests/api-concurrency.mjs`。脚本使用固定时间，每轮需独立样例库。

每批 5 人登录，确认 100 个不同用户 ID 后同时开始计时。每人提交 141 mmHg，再查当天趋势，100/100 均返回 1 条、均值 141。总用时 701 毫秒，不含登录。新增账号未配置阈值，100 条均为未评估，未生成预警。A 同场景记录为 1639 毫秒。

医生与家属随后对老人 3 同时提交相同测量，一次 200、一次 409。SQL 核对只有 1 条测量、1 条预警和 1 条通知。预期冲突单独判定。百人登录与混合负载见第 18 节。

## 12. 四角色桌面联调与缺陷复核

据 [A 的四角色桌面联调记录](https://github.com/liujiang781/ElderPulse/blob/aafe767/docs/A-四角色桌面联调.md)，前端 4735433 在 Edge 连接真实后端，四个角色分开登录。F01–F03 验证账号、解绑后拒绝访问、重绑恢复及公告发布与撤下。F04–F07 验证档案只读、录入 169 mmHg、医生处理预警及趋势可见。F08 验证草稿私有和定向发送。F09 验证消息、图片、模拟录音和断线后的 HTTP 补查。

管理员关系页此前无法列出老人。A 修正目录查询后完成页面复核，B 在 MySQL 集成用例中复核目录、关系和档案权限。上述九个模块的页面操作来自 A，B 本轮独立验证后端。合并版桌面与静态检查结果见第 17、18 节。

## 13. b313aa4 复测与安全证据

测试人 B，2026-12-30，Windows 本机隔离环境。后端 b313aa4 含 ContactController，前端与 ddab23a 一致，使用本轮修正后的虚构样本。JDK 21 编译目标 17，MySQL 8.0.46，Redis 5.0.14.1，Node 24，Edge 无头浏览器。数据库、压测、桌面联调分别使用新样例库。测试结束后停止临时服务。

| 范围 | 实测结果 | 复现方法 |
|----|----|----|
| 样例数据库 | DB01–DB10 全部通过 | 新库执行 schema.sql、seed.sql 和 tests/database-check.sql |
| 后端 | 27/27，含 MySQL 13 项和 Redis 2 项，无跳过 | 按第 10 节启用两个测试开关后执行 Maven verify |
| HTTP 自动化 | 演示 11/11，业务 5/5 | 第 1 节脚本，新增按老人校验名单及返回字段 |
| 桌面端 | Node 7/7，四角色分别登录，九模块页面均能打开 | frontend 下执行 node –test，浏览器经本地代理连接 mysql,redis |

### 身份和访问权限

以老人 3 为对象。匿名查名单和档案均为 401，管理员与非负责医生李娜均为 403，本人、有效绑定家属和负责医生均为 200。额外断言医生只看到王建国和陈晓，老人及家属只看到张伟。联系人只含 userId、displayName、role。授权名单与发送请求分别检查，防止列表加载后发生解绑。

![图5-2 主分支身份及对象授权结果，省略令牌和业务正文](figures/颐脉ElderPulse-六章技术报告/fig-5-2.png)

图5-2 主分支身份及对象授权结果，省略令牌和业务正文

### 白盒路径与覆盖率

A 的权限逻辑由 B 对照 AccessGuard.checkElder 复核。无会话先返回 401。活动账号按角色分支检查，老人本人、绑定家属和负责医生分别放行。非负责医生、关系已解除的家属及管理员均拒绝。B 的预警判定路径见第 3 节，测量冲突路径见第 10 节。

C 的报告直接发送逻辑由 B 核对。日期倒置在查询入口拒绝，无测量时禁用撰写，未选有效联系人时禁用确认，取消确认不发请求。确认后进入 HTTP 成功或失败分支。本轮桌面验证未选、点选陈晓和发送成功。日期倒置、空数据及主动取消仅做源码核对。越权发送 403 另见第 15 节，属于接口验证。

主分支 JaCoCo 行覆盖 581/668（87.0%），分支 183/262（69.8%）。健康服务 94/96 行，报告服务 76/77 行，均超过课程规定的核心模块 50% 行覆盖目标。联系人控制器由另启进程的 HTTP 测试覆盖，未计入本次 Maven 覆盖率。下图为 JaCoCo 原始总览，图中百分比列表示指令及分支，行覆盖率按 XML 的 LINE 计数计算。

![图5-3 主分支 JaCoCo 包级汇总](figures/颐脉ElderPulse-六章技术报告/fig-5-3.png)

图5-3 主分支 JaCoCo 包级汇总

## 14. b313aa4 压力与数据库一致性

按第 9 节脚本和第 11 节独立账号方法复现，关闭 Redis，避免限流改变计时结果。单个医生向同一老人提交不同时刻的测量。共 1800 次计时请求，无失败。50 并发写入均值 244 毫秒、P90 为 319 毫秒。100 并发写入均值 397 毫秒、P90 为 473 毫秒、最大 748 毫秒。档案和趋势的最大响应时间均不超过 59 毫秒。

![图5-4 两种并发场景的脚本输出汇总](figures/颐脉ElderPulse-六章技术报告/fig-5-4.png)

图5-4 两种并发场景的脚本输出汇总

独立账号实验中，每批 5 人登录后同时开始写入及回读，100/100 通过，共 532 毫秒，不含登录。随后医生和家属对老人 3 同时提交相同测量，得到 200 和 409 各一次。该次预期冲突不计入压力错误率。

![图5-5 MySQL 查询结果按样例库与老人分组](figures/颐脉ElderPulse-六章技术报告/fig-5-5.png)

图5-5 MySQL 查询结果按样例库与老人分组

计入预热，605 条异常测量各关联一条预警和一条通知。独立账号没有阈值，100 条未评估记录均未产生预警。另一次跨角色重复提交只保留一组记录。图 5-4、5-5 分别由脚本输出和 SQL 查询结果汇总生成，原始数字见测试证据目录。

## 15. 联系人、桌面交互与分支差异

### 主分支桌面复验

在 mysql,redis 下依次打开账号、关系、社区资讯、档案、测量、预警、趋势、报告和医患沟通。管理员连续切换账号、关系、资讯共 12 次，从 Playwright 发起点击至目标标题可见并再绘制两帧，耗时 29 至 42 毫秒。没有操作超时。此项只测本机切页，不计完整数据加载，也未对比旧版帧率。

医生打开王建国的建议报告时，未选收件人不能确认，点选陈晓后发送返回 200。家属无须输入数字编号即可查看张伟的对话并回复，返回 200。两次登录会话间验证文字到达、PNG 解码及模拟麦克风 WebM 元数据读取。断开家属端网络和 WebSocket，在医生端发送消息，恢复网络后家属看到漏收内容并恢复实时连接。

旧演示库消息 3、4 的媒体类型没有对应文件。新样例改为文字，保留编号、老人及收发关系。旧样例副本执行 repair-demo-chat.sql，首次各修复 1 行，再次各 0 行。页面实测可读，DB10 增加空附件引用检查。未改表结构。

### A 分支单独验证

以下结果来自 e0d8531，使用早于联系人改版的独立副本。Maven verify 为 30/30，JaCoCo 行覆盖 642/742（86.5%）、分支 202/296（68.2%）。另运行 Maven quality 配置，PMD 默认规则与 SpotBugs High 通过。合并版质量检查见第 17 节。

![图5-6 A 分支 Maven 与静态检查日志摘录](figures/颐脉ElderPulse-六章技术报告/fig-5-6.png)

图5-6 A 分支 Maven 与静态检查日志摘录

报告摘要通过 HealthRecordMapper.summarize 分组取总和与计数，Java 计算两位小数均值。旧版收件人输入场景下，向无权接收的老人 4 发送返回 403，向家属 5 发送返回 200。该分支单老人 100 并发写入 P90 为 469 毫秒，独立账号回读为 557 毫秒。不可把两次短测差异归因于单一改动。

两个实例共用隔离会话库及通知频道，执行 tests/redis-relay.mjs。两端家属各收一次 MESSAGE，医生未收到。两个实例日志均查到同一追踪号。管理端口健康状态均为 UP，管理端口的 env 与业务端口的健康路径均返回 404。Pub/Sub 只转发在线事件，断线后通过 HTTP 补查。

![图5-7 A 分支双实例通知和管理端口记录](figures/颐脉ElderPulse-六章技术报告/fig-5-7.png)

图5-7 A 分支双实例通知和管理端口记录

## 16. b313aa4 阶段结论与验收

| 需求 | 本轮结论 | 边界 |
|----|----|----|
| P01 查询 | 接口短测达到响应目标 | 仅抽测桌面切页，未测全部页面加载 |
| P02 保存 | 正式配置下 Redis 三轮 P90 中位数为 696 毫秒 | 100 并发写入，见第 18 节 |
| P03 并发 | 100 个账号同时登录成功 | 混合读写持续 60 秒，记录数核对一致 |
| P04 精度 | 数据库固定样本复核通过 | 手算与 JDBC 结果见第 4 节 |
| P05 权限 | 已列举的访问控制用例均符合预期 | 未对全部接口作穷举验证 |

早期样例中两条媒体消息缺少附件。修订后的样例使用文本记录，真实上传的图片和模拟录音通过回读验证。该阶段已执行用例无未关闭的功能失败。

第 17 至 19 节汇总合并版本的回归、部署与性能数据。

## 17. 合并版回归与联系人权限

B 在 Windows 上用 JDK 21、MySQL 8.0.46、Redis 5.0.14.1 和 Node 24 建立隔离环境，保留 B 修订的演示库及 HTTP 断言。PR \#13 合入 A 的优化和质量检查。PR \#14 仅更新测试与材料，frontend、backend/src/main 和 pom.xml 相对 21eca9e 无变化。下表区分构建和执行者。

| 版本及来源                     | Maven |           行覆盖 |         分支覆盖 |
|--------------------------------|------:|-----------------:|-----------------:|
| A，e0d8531，尚无联系人控制器   | 30/30 | 642/742（86.5%） | 202/296（68.2%） |
| B，21eca9e，含联系人代码       | 30/30 | 642/749（85.7%） | 202/298（67.8%） |
| B，02c95e8，新增六项联系人回归 | 36/36 | 650/749（86.8%） | 205/298（68.8%） |
| B，422e667，写入优化与会话修订 | 37/37 | 654/753（86.9%） | 208/300（69.3%） |
| B，17b25c5，测量作废与通知已读 | 39/39 | 669/768（87.1%） | 211/304（69.4%） |

独立环境启用 MySQL 与 Redis 两个测试开关，执行 Maven 质量构建。23 项 MySQL、2 项 Redis 和 14 项其他测试全部通过，无跳过。PMD 与 SpotBugs 高优先级检查通过。覆盖率取自本次构建的 JaCoCo XML，图 5-8 保留 02c95e8 的历史结果。

![图5-8 合并版 JaCoCo 总览（02c95e8）](figures/颐脉ElderPulse-六章技术报告/fig-5-8.png)

图5-8 合并版 JaCoCo 总览（02c95e8）

| 联系人场景 | 预期与实际一致 |
|----|----|
| 正常查询 | 负责医生见本人和绑定家属，老人及家属仅见负责医生。逐项核对三个返回字段 |
| 匿名或退出后复用 | 401 |
| 管理员、非负责医生、其他老人或跨老人家属 | 403 |
| 解绑后重绑 | 旧令牌先被拒绝，重新绑定后恢复 |
| 转诊 | 原医生失去访问权，新医生接手，联系人同步变化 |
| 停用 | 停用家属不可见，停用负责医生后老人得到空名单 |

## 18. 桌面、构建与压力复验

### 前端白盒与生产构建

C 在 d19d082 选取 routes.js 的 resolve，按 menu 调用和目标匹配的两个判定计算，7 个节点、8 条边，圈复杂度 3。未登录请求 stats 返回 login，医生请求 stats 返回 stats，家属请求 users 返回 forbidden。原始证据见 C 交付目录的验证/路径.txt。该版本前端源码与本次主分支一致。

![图5-9 C 的角色路由控制流](figures/颐脉ElderPulse-六章技术报告/fig-5-9.png)

图5-9 C 的角色路由控制流

C 的初次打包因本地缺少 Vite 且 DNS 失败而中止。B 在新目录安装依赖，运行 Vite 7.3.8 build，生成 index.html、CSS 和 JS。四种可选字体未随仓库提供，浏览器回退显示。前端自动化 7/7 通过。首次通过浏览器拦截替换静态文件时等待实时连接超时，改以 Vite preview 直接加载构建产物并代理 HTTP 与 WebSocket 后，文字、图片、模拟 WebM 和断线补查均通过。备用启动器独立复验同样通过。

### MySQL 与 Redis 联合场景

B 对 21eca9e 的四角色浏览器联调使用真实业务接口。管理员连续切页 12 次，按第 15 节方法用时 29 至 39 毫秒。医生未选择收件人时按钮禁用，点选后报告发送 200，家属回复 200。两个后端共用独立会话库和频道，家属两端各收到一次 MESSAGE，医生收到零次。相同追踪号出现在两个实例日志。管理端健康状态均为 UP，管理端 env 和业务端健康路径均为 404。

![图5-10 双实例定向推送和管理端口检查（21eca9e）](figures/颐脉ElderPulse-六章技术报告/fig-5-10.png)

图5-10 双实例定向推送和管理端口检查（21eca9e）

### 并发和写入一致性

B 在 21eca9e 上按第 9 节方法关闭 Redis，1800 次计时请求均成功。50 和 100 并发单老人写入 P90 分别为 340 和 445 毫秒。100 个不同账号分批登录后并发写入与回读共 646 毫秒。含预热的异常测量、预警和通知各 605 条。医生和家属同时提交同一读数返回一次 200、一次 409，三表各保留一条。

![图5-11 B 的合并版脚本聚合（21eca9e）](figures/颐脉ElderPulse-六章技术报告/fig-5-11.png)

图5-11 B 的合并版脚本聚合（21eca9e）

### 同一老人并发写入的正式配置复测

PR \#17 将测量写入按老人编号分配到 1,024 个公平信号量，每组最多两个请求进入事务调用。服务锁定老人后，用一次查询核对角色、绑定、指标、阈值与相邻读数。JDBC 启用预编译缓存与本地会话状态，跨实例互斥仍由 MySQL 行锁保证。

刘梦阳在 JDK 17、MySQL 9.6、Redis 3.2.100 下复测。压测时每分钟测量上限调整为 1,200，正式配置保留默认值。Redis 三轮 100 并发写入 P90 分别为 1,199、696、590 毫秒，两轮达到 1 秒目标。中位数从优化前的 1,120 毫秒降到 696 毫秒，下降 37.9%。仅 MySQL 一轮为 672 毫秒。

四轮共 7,200 次计时请求，失败 0 次。每轮含预热共 605 条测量，对应 605 条预警和 605 条通知。独立账号分批登录后并发写入与回读共 542 毫秒。

### 百人登录与混合负载

测试时将单 IP 每分钟登录上限调至 150。100 个账号同时登录，全部成功，P90 为 2,914 毫秒。随后 100 人各自写入并查询，60 秒内写入 2,850 次、查询 8,725 次，P90 分别为 38 和 25 毫秒。数据库核对 100 位老人的 2,850 条记录一致。

## 19. 成果包复验与结果

通过 5173 端口代理请求新版 JAR。家属作废返回 403，空白或 201 字符的原因返回 400。负责医生提交 200 字符的原因成功，重复作废返回 409。

作废老人 3 的记录 4 后，12 月 20 日至 25 日的收缩压剩 5 条，均值 124 mmHg，异常 1 条。对应预警通知消失，按原时间补录 121 mmHg 返回 NEW。

家属两次提交通知 1、2，只有本人的通知 2 移出未读列表。医生的通知 1 仍未读。空数组、编号 0 和 501 项返回 400，500 项请求成功。

在独立 MySQL 8.0.46 实例中导入样例，使用成果包内的 JAR 和 Vue 构建产物，通过 5173 端口访问业务服务。数据库检查 10/10，业务 HTTP 6/6。新增公告用例验证管理员编辑、撤下、老人列表更新及越权拒绝。

同一标签页刷新后可恢复有效会话，退出或过期后不会恢复。登录凭据错误与会话过期使用不同提示。家属绑定和医生分配分别确认，通知可逐条或全部标为已读，聊天图片支持预览。前端新增的两项自动化测试覆盖登录提示和会话恢复。

P01 查询、P02 保存、P03 并发访问、P04 统计精度和 P05 访问控制均有对应测试记录。同一老人集中写入与百人分别写入按不同场景统计。合并版本保留对象授权、重复确认和事务回滚校验。

# 第六章 项目总结与团队协作报告

## 成果与目标完成情况

系统支持三种人工来源录入、趋势查询、预警处置、定向报告与医患沟通。PR \#17 合入会话恢复、通知摘要、聊天图片预览和并发写入优化。正式配置的四轮测试共 7,200 次计时请求，均成功。

## 阶段协作

| 成员 | 当前可定位的成果 | 仓库证据 |
|----|----|----|
| A 刘梦阳 | 项目计划、体系结构、后端实现、Redis 优化与桌面联调 | feature/system，b3de071、e0d8531、b20e209、aafe767 |
| B 梁雯惠 | 需求、用例、关系模型、固定统计样本、测试与报告汇总 | qiren，7316707、cd94ef6、f3dfe67、80ee5b3 |
| C 程婉芯 | 四角色桌面页面、接口客户端及前端回归 | feature/frontend-c，cc68e93、7c04b54、d19d082 |

刘梦阳负责架构与后端，梁雯惠负责需求、设计、数据库与测试，程婉芯负责桌面前端。团队采用线下集中开发，通过个人分支和合并请求集成成果。

## 协作与改进

管理员需要查看老人目录才能分配医生，但不能因此取得健康档案读取权限。项目组把目录、关系和档案拆成三组断言，用四个角色分别验证。该案例说明，拒绝越权与保障正常功能需要同时检查。

刘梦阳在线下审阅中指出分工表、服务类名和测试基线不一致。梁雯惠统一需求与报告的分工说明，对照源码修订详细设计，明确测量批次、会话所属老人和草稿可见范围，并在合并版本复测。

## 参考材料

- A 的后端核心技术与实现说明、系统部署与运行说明、合并后性能与联系人权限复测、AI 使用说明

- C 的界面设计、测试记录、用户操作与前端部署、个人贡献与 AI 使用记录

- 《软件系统开发实践》项目实践指导书（2026 版）

- 项目分工、接口约定、需求与数据库设计说明

- 项目源码与提交历史　https://github.com/liujiang781/ElderPulse
