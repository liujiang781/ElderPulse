-- F07 统计交接示例。使用已通过对象鉴权的老人 ID。
-- 接口层将带偏移量的时间统一换算成北京时间，再绑定这些参数。
-- 页面日期“两端含当天” [12-20, 12-25] 换算为 [12-20 00:00, 12-26 00:00)。
USE elder_pulse;
SET @elder_id = 3, @metric_code = 'SYS_BP',
    @start_at = '2026-12-20 00:00:00', @end_at = '2026-12-26 00:00:00';

-- A 接入时用预编译参数替换会话变量，并在一致性读事务中执行两条查询。
SELECT r.record_id, r.measured_at, r.metric_value, r.source, r.is_abnormal, m.unit
FROM metric_dict AS m
JOIN health_record AS r ON r.metric_id = m.metric_id AND r.voided_at IS NULL
WHERE m.metric_code = @metric_code
  AND r.elder_user_id = @elder_id
  AND r.measured_at >= @start_at AND r.measured_at < @end_at
ORDER BY r.measured_at, r.record_id;

SELECT COUNT(*) AS record_count,
       ROUND(AVG(r.metric_value), 2) AS average_value,
       COUNT(CASE WHEN r.is_abnormal = 1 THEN 1 END) AS abnormal_count
FROM metric_dict AS m
JOIN health_record AS r ON r.metric_id = m.metric_id AND r.voided_at IS NULL
WHERE m.metric_code = @metric_code
  AND r.elder_user_id = @elder_id
  AND r.measured_at >= @start_at AND r.measured_at < @end_at;
