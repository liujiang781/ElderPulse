-- 仅修复旧演示库中两条没有文件、没有文字的固定占位消息。先确认当前库为演示库。
START TRANSACTION;
UPDATE chat_message m
JOIN sys_user s ON s.user_id=m.sender_id AND s.username='family_chen'
JOIN sys_user r ON r.user_id=m.receiver_id AND r.username='doc_zhang'
JOIN sys_user e ON e.user_id=m.elder_user_id AND e.username='elder_wang'
SET m.content_type='TEXT', m.content='张医生，王建国今天的测量记录已经录好了，您能看到吗？'
WHERE m.message_id=3 AND m.elder_user_id=3 AND m.sender_id=5 AND m.receiver_id=1
  AND m.content_type='IMAGE' AND m.content IS NULL AND m.attachment_url IS NULL;
SELECT ROW_COUNT() AS repaired_3;
UPDATE chat_message m
JOIN sys_user s ON s.user_id=m.sender_id AND s.username='doc_zhang'
JOIN sys_user r ON r.user_id=m.receiver_id AND r.username='family_chen'
JOIN sys_user e ON e.user_id=m.elder_user_id AND e.username='elder_wang'
SET m.content_type='TEXT', m.content='看到了，谢谢。您可以在趋势分析里查看这周的记录。'
WHERE m.message_id=4 AND m.elder_user_id=3 AND m.sender_id=1 AND m.receiver_id=5
  AND m.content_type='VOICE' AND m.content IS NULL AND m.attachment_url IS NULL;
SELECT ROW_COUNT() AS repaired_4;
COMMIT;
