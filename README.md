# 颐脉 ElderPulse

社区智慧养老健康监测平台 · 第十题 · 三人四天，32 学时

[分工与验收](docs/三人四天分工与验收计划.md) · [任务跟踪](docs/任务跟踪表.md) · [项目计划书](docs/01-项目开发计划书.md) · [权限与约束](docs/02-权限与约束.md) · [体系结构](docs/03-体系结构设计.md) · [接口约定](docs/接口约定.md)

## 本机联调

D1 版本只提供演示页和三来源心率样例。使用 JDK 17、Maven 3.9.x，首次构建需要下载依赖或已有本地缓存。在仓库根目录执行：

```powershell
mvn -f backend/pom.xml package
java -jar backend/target/elderpulse-0.1.0.jar --spring.profiles.active=demo
```

访问 [联调页](http://127.0.0.1:8080/) 或 [JSON 样例](http://127.0.0.1:8080/api/demo/records)。预期按 ELDER、FAMILY、DOCTOR 顺序显示 72、81、75。Ctrl+C 停止。若 8080 已被占用，在启动命令末尾加 `--server.port=18089`，访问地址同步改端口。默认不启用 demo。

若终端的 Maven 仍为 3.6.1，可在 IDEA 中导入 backend/pom.xml，用 Maven 3.9.x 构建；或直接以 JDK 17 运行 ElderPulseApplication，程序参数设置为 `--spring.profiles.active=demo`。仅执行测试用 `mvn -f backend/pom.xml test`。

## 三人协作

1. 每人使用自己的 Git 身份。首次从 [GitHub](https://github.com/liujiang781/ElderPulse) 克隆，已有仓库先确认工作区无未保存的修改，再执行 `git switch main` 和 `git pull --ff-only origin main`。
2. 从最新 main 新建短期分支，如 `git switch -c feature/health`。A 负责 system，B 负责 health，C 负责 frontend。共享接口改动先更新约定并通知使用方。
3. 使用 `git add <具体文件>` 和 `git diff --cached` 检查范围，按功能提交，如 `feat(F05): 保存测量来源`。不提交密码、本地配置或真实健康资料。
4. 推送本人分支，发起合并请求，附功能编号、复现方法和测试结果。由分工表的审查人复核，A 合并通过的改动。每日同步[任务表](docs/任务跟踪表.md)，每人保留本人的提交和审查记录。

## 当前目录

- backend 为 Spring Boot 后端，构建产物和测试报告位于本地 backend/target。
- docs 为课程计划、需求与设计材料。B 后续维护 database 脚本，C 后续建立 frontend 项目。
