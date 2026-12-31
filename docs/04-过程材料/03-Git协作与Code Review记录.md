# Git 协作与 Code Review 记录

仓库 https://github.com/liujiang781/ElderPulse 。统计截至 qiren 分支 089e986，按作者字段统计可达提交，合并和普通提交分列。

| Git 作者 | 非合并 | 合并 | 合计 | 主要分支或来源 |
|---|---:|---:|---:|---|
| liumengyang | 17 | 4 | 21 | feature/system 及主分支文档 |
| unknown | 14 | 4 | 18 | qiren 的数据库、测试、报告与答辩材料 |
| qiren060616 | 1 | 7 | 8 | 需求说明书及仓库合并 |
| cwx | 19 | 2 | 21 | feature/frontend-c |
| 暮雨 | 0 | 8 | 8 | PR 合并 |
| 合计 | 51 | 25 | 76 | 去重后的 Git 提交对象 |

按分支和提交内容归属，刘梦阳 17 次、梁雯惠 15 次、程婉芯 19 次非合并提交。梁雯惠的 15 次包含 unknown 名下的 14 次及 qiren060616 的 7316707。合并单列，提交数不折算为贡献比例。

复算命令为 git shortlog -sn --no-merges 089e986 和 git shortlog -sn --merges 089e986。

## 主要合并与评审依据

[PR #12](https://github.com/liujiang781/ElderPulse/pull/12) 合并前端和联系人查询。[PR #13](https://github.com/liujiang781/ElderPulse/pull/13) 合并后端优化。[PR #14](https://github.com/liujiang781/ElderPulse/pull/14) 补充联系人权限测试与部署记录。[PR #15](https://github.com/liujiang781/ElderPulse/pull/15) 整合数据库、复测报告及答辩材料。

刘梦阳记录在合并过程中审阅梁雯惠的需求分析、技术选型和程婉芯的前端功能，意见通过日常交流反馈。程婉芯记录 PR #12 正式 GitHub Review 为 0 次，讨论及行内评论均为 0 条。以下为可追溯的审阅和联调问题，按问题列示。

| 核对对象与参与方 | 发现 | 处理及证据 |
|---|---|---|
| 数据源、统计和聊天归属，B 复测、A 修复 | 初始数据源启动失败，未评估值和会话归属处理不完整 | 02651b6 修复，测试报告 BE-01 至 BE-03 复验 |
| 权限测试，A 与 B | 本地与仓库用例数相差一项 | aedcece 补入权限回归 |
| 管理员关系页，A、C 联调，B 复查 | 可查账号但老人目录为空 | b3de071 修复列表，管理员读档案仍返回 403 |
| 联系人，C 修改、A 补测、B 验收 | 私信与报告要求手填数字编号 | d19d082 增加授权名单，b20e209 补六项测试，合并版后端 36/36 |
| 样例附件，C 反馈、B 修订 | 预设图片与录音缺少文件 | cd94ef6 将占位样例调整为文本，测试真实上传及回读 |
