-- 仅用于新建隔离样例库。复用样例老人的虚构密码，禁止在业务库执行。
INSERT INTO sys_user(username, password_hash, real_name, role)
WITH RECURSIVE seq(n) AS (
  SELECT 0 UNION ALL SELECT n + 1 FROM seq WHERE n < 99
)
SELECT CONCAT('ep_load_', n), u.password_hash, CONCAT('压测老人', n), 'ELDER'
FROM seq JOIN sys_user u ON u.username = 'elder_wang';
