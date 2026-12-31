# 在另一台电脑初始化演示数据库

每台电脑可独立运行 MySQL 8。数据库名为 `elder_pulse`，编码为 UTF-8。演示数据来自仓库内的虚构样本，接收方使用自己本机的 MySQL 账号和密码。

## 旧库升级与测量作废

新库的 schema.sql 已包含作废字段。已有库先备份，在 MySQL 客户端执行以下检查。若三个字段均不存在，在仓库根目录启动的客户端中执行一次 `SOURCE sql/migrate-record-void.sql;`，然后重启新版后端。不要在已有库重跑建表或样例脚本。

```sql
USE elder_pulse;
SHOW COLUMNS FROM health_record LIKE 'void%';
```

负责医生在「测量记录」中选择作废并填写原因，再按原测量时间补录正确值。原始读数、作废医生、时间和原因留在库中，作废记录不参与后续查询、重复判定、预警和报告统计。已发送报告保持原样。旧版后端未过滤作废记录，升级后请使用新版后端。

## 从仓库导入

1. 准备一个没有 `elder_pulse` 业务表的独立演示实例。从仓库根目录打开终端，使用具备建库建表权限的本机账号连接。账号名不同就替换 `root`，连接时按提示输入本机 MySQL 密码。

   ```text
   mysql --host=127.0.0.1 --port=3306 --user=root --password --default-character-set=utf8mb4
   ```

2. 在 `mysql>` 提示符下，逐条运行。前一条成功后再运行下一条。

   ```sql
   SOURCE sql/schema.sql;
   SOURCE sql/seed.sql;
   SOURCE sql/statistics.sql;
   SOURCE tests/database-check.sql;
   ```

   Workbench 中可分别打开相同的 SQL 文件，按顺序执行。若终端找不到 `mysql`，可用 Workbench 或本地 MySQL 安装目录下的客户端。

3. 统计应返回王建国的 6 条收缩压记录，均值 126.83 mmHg，异常 2 次。验收检查应显示 DB01–DB10 的 `ok` 均为 1。

仓库脚本使用固定样例 ID。已有 `elder_pulse` 表时，可直接运行查询和验收脚本检查数据，或者在另一个独立实例初始化。

## 从演示数据 ZIP 导入

解压后在该目录打开终端。按上一节的命令连接本机演示实例，再执行以下两个文件。

```sql
SOURCE elderpulse-demo.sql;
SOURCE verify-demo.sql;
```

`elderpulse-demo.sql` 由仓库建表与样例脚本拼合，首次建库要求实例中没有同名数据库。`verify-demo.sql` 包含只读统计与十项验收检查。已有同名库时请选择另一个实例，或直接核对现有库。

## 供后端连接

以连接到各自电脑上的数据库为例，在本机或 IDE 中配置 `DB_URL=jdbc:mysql://127.0.0.1:3306/elder_pulse?serverTimezone=Asia/Shanghai`、`DB_USER` 与 `DB_PASSWORD`。请区分 MySQL 连接账号和网页演示账号。后者见 [seed.sql](seed.sql)。

使用包含后端修复 `02651b6` 的版本启动。MySQL profile 按本地连接变量启用数据源。旧版 BE-01 的临时配置与复现结果归档在[测试报告](../docs/05-系统测试报告.md)，当前启动步骤见[后端接入说明](../docs/后端接入说明.md)。

构建后从仓库根目录启动。业务接口可在 `http://127.0.0.1:8080/swagger-ui/index.html` 验证。

```text
mvn -f backend/pom.xml package
java -jar backend/target/elderpulse-0.1.0.jar --spring.profiles.active=dev,mysql
```
