-- 在已导入 schema.sql、seed.sql 的独立演示库执行。
-- 每项 ok 应为 1。预期值绑定到仓库中的固定样本，业务写入后应换一套干净样本。
USE elder_pulse;

SELECT 'DB01/表和样例数量' AS case_id,
       ((SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = DATABASE() AND table_type = 'BASE TABLE') = 12
        AND (SELECT COUNT(*) FROM sys_user) = 7
        AND (SELECT COUNT(*) FROM health_record) = 13) AS ok
UNION ALL
SELECT 'DB02/解除关系',
       ((SELECT COUNT(*) FROM family_binding WHERE family_user_id = 5 AND status = 1 AND elder_user_id = 3) = 1
        AND (SELECT COUNT(*) FROM family_binding WHERE family_user_id = 5 AND status = 0 AND elder_user_id = 4) = 1
        AND (SELECT COUNT(*) FROM doctor_elder WHERE doctor_user_id = 2 AND elder_user_id = 3 AND status = 0) = 1)
UNION ALL
SELECT 'DB03/三来源和测量时间排序',
       (GROUP_CONCAT(source ORDER BY measured_at, record_id) = 'ELDER,FAMILY,DOCTOR,ELDER,FAMILY,DOCTOR'
        AND COUNT(*) = 6)
FROM health_record
WHERE elder_user_id = 3 AND metric_id = 1
UNION ALL
SELECT 'DB04/半开区间',
       COUNT(*) = 2 AND AVG(metric_value) = 113 AND SUM(is_abnormal = 1) = 2
FROM health_record
WHERE elder_user_id = 3 AND metric_id = 1
  AND measured_at >= '2026-12-23 00:00:00' AND measured_at < '2026-12-25 00:00:00'
UNION ALL
SELECT 'DB05/空区间',
       COUNT(*) = 0 AND AVG(metric_value) IS NULL AND COUNT(CASE WHEN is_abnormal = 1 THEN 1 END) = 0
FROM health_record
WHERE elder_user_id = 3 AND metric_id = 1
  AND measured_at >= '2026-12-26 00:00:00' AND measured_at < '2026-12-27 00:00:00'
UNION ALL
SELECT 'DB06/未评估与正常区分',
       COUNT(*) = 4 AND COUNT(CASE WHEN is_abnormal IS NULL THEN 1 END) = 3
       AND COUNT(CASE WHEN record_id = 3 AND is_abnormal = 0 THEN 1 END) = 1
FROM health_record WHERE record_id IN (3, 9, 10, 13)
UNION ALL
SELECT 'DB07/同次血压测量',
       COUNT(*) = 2 AND COUNT(DISTINCT metric_id) = 2 AND COUNT(DISTINCT elder_user_id) = 1
       AND COUNT(DISTINCT measured_at) = 1 AND COUNT(DISTINCT entered_by) = 1 AND COUNT(DISTINCT source) = 1
FROM health_record WHERE batch_id = '00000000-0000-4000-8000-000000000001'
UNION ALL
SELECT 'DB08/历史预警一致性',
       COUNT(*) = 0
FROM health_record AS r LEFT JOIN alert_record AS a ON a.record_id = r.record_id
WHERE (r.is_abnormal <=> 1) <> (a.alert_id IS NOT NULL)
   OR a.elder_user_id <> r.elder_user_id OR a.metric_id <> r.metric_id OR a.metric_value <> r.metric_value
UNION ALL
SELECT 'DB09/报告草稿与收件人',
       ((SELECT COUNT(*) FROM health_report WHERE status = 'DRAFT' AND receiver_id IS NULL AND sent_at IS NULL) = 1
        AND (SELECT COUNT(*) FROM health_report WHERE status = 'SENT' AND receiver_id = 5 AND sent_at >= created_at) = 1)
UNION ALL
SELECT 'DB10/会话老人归属',
       (COUNT(*) = 5 AND COUNT(CASE WHEN content_type IN ('IMAGE','VOICE') AND NULLIF(TRIM(attachment_url), '') IS NULL THEN 1 END) = 0
        AND COUNT(CASE WHEN elder_user_id = 3 AND (sender_id = 5 OR receiver_id = 5) THEN 1 END) = 2)
FROM chat_message;
