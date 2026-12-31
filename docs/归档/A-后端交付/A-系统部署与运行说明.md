# 颐脉本地部署与验收

用于技术报告第四章第 4 节。课程演示采用 Windows 本地 JAR 和 Vite 服务。数据库使用虚构样例，服务只供本机访问。下文命令以 PowerShell 7、仓库根目录为起点。

## 1. 选择可用版本

| 场景 | 版本范围与前提 |
|---|---|
| 前后端合并版 | feature/system 的 8960aa5 同时包含前端、联系人接口和后端优化，按下文启动。 |
| 后端质量复现 | feature/system 的 e0d8531，包含质量检查、监控与跨实例消息。该提交中无 frontend 目录。 |
| 已执行桌面验证 | C 的 4735433 和 A 的管理员列表修复，见[联调记录](A-四角色桌面联调.md)。 |
| 新版联系人演示 | C 的 d19d082 依赖同一提交中的 ContactController。前后端合并后须重新打包并重启，不能直接使用 e0d8531 的旧 JAR。 |

在最终交付目录执行以下检查。若缺少前端或联系人控制器，先核对分支及合并版本。

```powershell
git rev-parse HEAD
Test-Path frontend/package.json
Test-Path backend/src/main/java/cn/elderpulse/modules/chat/controller/ContactController.java
java -version
mvn -version
node -v
mysql --version
```

参考环境为 JDK 17、Maven 3.9、Node 24、MySQL 8 系列或已验证的 9.6 隔离实例。默认前端 5173、后端 8080、MySQL 3306，可选 Redis 6379。管理端口默认随机分配，以下示例固定为 18571。

## 2. 初始化数据

仅在专用空实例执行，确认没有需保留的 elder_pulse 库。将下列示例中的数据库管理员账号替换为本机实际账号，密码交互输入。使用 MySQL 客户端的 source 命令时工作目录应为仓库根目录。

```powershell
mysql --default-character-set=utf8mb4 -h 127.0.0.1 -P 3306 -u root -p
```

进入 MySQL 客户端后依次执行，检查失败时停止导入并核对实例和字符集。

```text
source sql/schema.sql
source sql/seed.sql
source sql/statistics.sql
source tests/database-check.sql
exit
```

初始样例共 7 个账号、13 条测量。先核对 DB01–DB10，再进行写入演示。专用压测数据不得混入演示库。

非交互导入时，MySQL 9.6 客户端可能把 `-e "source ..."` 当作 SQL 并返回 1064。可在仓库根目录用 PowerShell 7 将 UTF-8 内容逐个送入客户端，按实际情况调整端口和账号。

```powershell
$OutputEncoding = [Text.Encoding]::UTF8
foreach ($file in 'sql/schema.sql','sql/seed.sql','sql/statistics.sql','tests/database-check.sql') {
    Get-Content -LiteralPath $file -Raw -Encoding utf8 |
        mysql --default-character-set=utf8mb4 -h 127.0.0.1 -P 3306 -u root -p
    if ($LASTEXITCODE -ne 0) { throw "导入失败 $file" }
}
```

## 3. 启动后端

使用已获得该样例库访问权限的应用账号。以下配置仅作用于当前终端，勿将密码保存到仓库。

```powershell
$cred = Get-Credential -Message "输入本机 MySQL 应用账号和密码"
$env:DB_USER = $cred.UserName
$env:DB_PASSWORD = $cred.GetNetworkCredential().Password
$env:DB_URL = "jdbc:mysql://127.0.0.1:3306/elder_pulse?serverTimezone=Asia/Shanghai"
$env:UPLOAD_DIR = Join-Path $PWD "uploads"
mvn -f backend/pom.xml package
if ($LASTEXITCODE -ne 0) { throw "打包失败，检查 Maven 输出" }
java -jar backend/target/elderpulse-0.1.0.jar --spring.profiles.active=mysql --management.server.port=18571
```

若演示 Redis，先停止上面的 Java 进程，在同一终端设置独立 Redis 连接参数。按实例要求设置 SPRING_DATA_REDIS_PASSWORD。各节点需使用相同频道，其他测试环境应另选频道。

```powershell
$env:SPRING_DATA_REDIS_HOST = "127.0.0.1"
$env:SPRING_DATA_REDIS_PORT = "6379"
$env:SPRING_DATA_REDIS_DATABASE = "0"
$env:ELDERPULSE_NOTIFICATION_CHANNEL = "elderpulse:demo:notifications"
java -jar backend/target/elderpulse-0.1.0.jar --spring.profiles.active=mysql,redis --management.server.port=18571
```

## 4. 启动前端并检查服务

在含 frontend 的完整交付版本中新开终端，先检查后端，再启动页面。

```powershell
Invoke-RestMethod http://127.0.0.1:18571/actuator/health
Set-Location frontend
npm install
npm test
npm run build
npm run dev
```

管理端口应返回 UP。浏览器打开 http://127.0.0.1:5173 ，使用正式登录入口。账号密码查阅 sql/seed.sql 的课程演示说明。不要用本地模拟页面代替真实接口验收。

## 5. 现场演示顺序

1. 管理员 admin 打开关系管理，确认老人 3 关联家属 5 和医生 1。
2. 老人 elder_wang 录入虚构测量，家属 family_chen 在独立浏览器会话中回查。
3. 医生 doc_zhang 查看趋势、处理预警、保存私有草稿，选择家属并发送。核对仅收件人收到报告。
4. 医生和家属互发文字、新图片及语音。断线后恢复连接，核对历史补查。样例中原有两条旧附件无对应实物，以本轮新上传的附件作演示。
5. 演示完成后退出账号，在前后端终端分别按 Ctrl+C。仅停止本次专门启动的数据库服务。保留需要的样例和附件，关闭配置凭据的终端。

**排查顺序。** 无法登录时先检查 8080 和数据库连接。联系人为空时核对账号关系，再确认后端已包含 contacts 接口。管理端口冲突时修改 management.server.port。返回 429 时按 Retry-After 等待窗口重置。双实例启动、频道和测试开关见[接入说明](../../01-软件系统/后端接入说明.md)。

## 6. 合并版干净环境验收记录

2026-12-30，Codex 在本机自动验收 feature/system 的 `8960aa5`，结果通过。[验收输出](../测试证据/evidence/8960aa5/deployment/)保留数据库检查、构建、健康状态和浏览器操作记录。

从本地 Git 仓库以 `git clone --no-local` 独立检出已推送的提交。沿用 Windows 上的 JDK 17、Maven 3.9.14、Node 24、MySQL 9.6 和 Redis 3.2.100 工具。Maven 本地仓库、npm 缓存、MySQL 数据目录和附件目录均从空目录开始。未使用工作区中尚未提交的 6 项联系人测试。

| 检查 | 实测结果 |
|---|---|
| 数据库 | 新实例监听 127.0.0.1:33382，按第 2 节逐个导入，DB01–DB10 全部通过。应用账号仅具备样例库的查询和增删改权限 |
| 后端 | Maven 下载超时后重试，JAR 打包成功。另用独立样例库和 Redis 16382 打开两个测试开关，30 项通过，0 跳过。MySQL 模式启动后健康检查返回 UP |
| 前端 | npm 安装、7 项测试、生产构建通过。4 个可选字体未随仓库发布，浏览器使用回退字体 |
| 浏览器 | Edge 通过 5173 连接 8080 的真实服务。四角色登录退出、测量与预警、趋势、草稿、指定家属收件、联系人选择、实时聊天、图片、模拟麦克风录音、断线补收、公告均通过。解绑后联系人接口返回 403，重绑后恢复 |

本次验证范围为本机隔离部署。浏览器使用 MySQL 模式，Redis 在后端集成测试中启用。实体麦克风和其他机器上的安装尚未验证。验收结束后已停止本轮服务。
