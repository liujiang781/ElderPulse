# 颐脉 ElderPulse

社区智慧养老健康监测平台 · 第十题 · 三人四天，32 学时

## 项目导航

| 分类 | 常用入口 |
|---|---|
| 软件系统 | [数据库初始化](sql/README.md) · [后端启动](docs/01-软件系统/后端接入说明.md) · [前端启动](frontend/README.md) · [桌面演示](docs/01-软件系统/桌面操作与复验.md) |
| 技术报告 | [六章报告 Word](docs/02-技术报告/颐脉ElderPulse-六章技术报告.docx) · [在线阅读](docs/02-技术报告/颐脉ElderPulse-六章技术报告.md) · [阶段文档](docs/02-技术报告/阶段文档/) |
| 答辩材料 | [演示文稿](docs/03-答辩材料/颐脉ElderPulse-课程答辩.pptx) · [逐页讲稿](docs/03-答辩材料/答辩讲稿.md) |
| 过程材料 | [AI、架构决策与协作记录](docs/04-过程材料/) · [任务跟踪](docs/04-过程材料/项目管理/任务跟踪表.md) |

[完整文档目录](docs/README.md)收录接口约定、验收记录和历史证据。四角色登录使用 MySQL 模式。下方 demo 模式用于检查样例接口。

## 本机联调

使用 JDK 17、Maven 3.9.x，首次构建需要下载依赖或已有本地缓存。在仓库根目录执行：

```powershell
mvn -f backend/pom.xml package
java -jar backend/target/elderpulse-0.1.0.jar --spring.profiles.active=dev,demo
```

访问 [联调页](http://127.0.0.1:8080/) 或 [JSON 样例](http://127.0.0.1:8080/api/demo/records)。预期按 ELDER、FAMILY、DOCTOR 顺序显示 72、81、75。Ctrl+C 停止。若 8080 已被占用，在启动命令末尾加 `--server.port=18089`，访问地址同步改端口。默认不启用 demo。

若终端的 Maven 仍为 3.6.1，可在 IDEA 中导入 backend/pom.xml，用 Maven 3.9.x 构建；或直接以 JDK 17 运行 ElderPulseApplication，程序参数设置为 `--spring.profiles.active=demo`。仅执行测试用 `mvn -f backend/pom.xml test`。

## 环境与私有配置

将项目交给其他同学时，可按[演示数据库复现说明](sql/README.md)在各自电脑初始化相同的虚构样例，再运行统计与验收 SQL。

默认只监听本机，不连接数据库。dev 开启 [Swagger UI](http://127.0.0.1:8080/swagger-ui/index.html)，demo 提供虚构记录与规则预览。两者均只用于开发。详见[后端接入说明](docs/01-软件系统/后端接入说明.md)。

**不要把密码、密钥或真实数据库地址写入 src/main/resources 下的公共配置。** 这些文件会进入 Git 和 JAR。建议在 IDE 运行配置的环境变量中设置 DB_USER、DB_PASSWORD，可选 DB_URL。启用 mysql 后生效。Spring Boot 不自动读取 .env。

也可在启动工作目录下新建 `config/application-local.properties`，填写 DB_USER、DB_PASSWORD 和可选 DB_URL，启用 `dev,mysql,local`。仓库根目录和 backend 下的这两个外部 config 目录均已忽略。不要将该文件复制到源码、截图或提交包中。用 `git check-ignore -v config/application-local.properties` 核对忽略规则。

## 三人协作

1. 每人使用自己的 Git 身份。首次从 [GitHub](https://github.com/liujiang781/ElderPulse) 克隆，已有仓库先确认工作区无未保存的修改，再执行 `git switch main` 和 `git pull --ff-only origin main`。
2. A 在 `feature/system` 维护全部后端、接口和部署。B 负责需求、数据库、测试与报告汇总，C 负责全部前端及页面联调。各自使用个人分支，共享接口改动先更新约定并通知使用方。
3. 使用 `git add <具体文件>` 和 `git diff --cached` 检查范围，按功能提交，如 `feat(F05): 保存测量来源`。不提交密码、本地配置或真实健康资料。
4. 推送本人分支，发起合并请求，附功能编号、复现方法和测试结果。由分工表的审查人复核，A 合并通过的改动。每日同步[任务表](docs/04-过程材料/项目管理/任务跟踪表.md)，每人保留本人的提交和审查记录。

## 当前目录

- backend 为 Spring Boot 后端，构建产物和测试报告位于本地 backend/target。
- sql 为建库及样例数据脚本。按[后端接入说明](docs/01-软件系统/后端接入说明.md)启用 mysql 进行业务联调。
- frontend 为 Vue 桌面端，tests 存放接口、并发与数据库检查脚本。
- docs 按成果类别管理报告、答辩、过程材料和历史证据。

## Word 与 Markdown 文档同步

- 需求规格说明书 · [Word](docs/02-技术报告/《社区智慧养老健康监测平台》需求规格说明书.docx) · [Markdown](docs/02-技术报告/《社区智慧养老健康监测平台》需求规格说明书.md)
- 六章技术报告 · [Word](docs/02-技术报告/颐脉ElderPulse-六章技术报告.docx) · [Markdown](docs/02-技术报告/颐脉ElderPulse-六章技术报告.md)

内容或插图变更时，先更新对应 Word 文件，再用 Python 3.10+ 和 Pandoc 3.13 从仓库根目录运行：

```text
python docs/sync_word_markdown.py
python docs/sync_word_markdown.py --check
```

脚本按 Word 中的位置放置 Markdown 插图，重建目录链接，并把图片保存到 `docs/02-技术报告/figures`。检查通过后，将两种格式与变动的图片一并提交。Word 中的分页、字体和尺寸由 Word 文件保存。
