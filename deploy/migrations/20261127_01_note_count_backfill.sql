-- 按点赞关系回填笔记点赞数。
-- 只更新在 t_note_like 中存在记录的笔记，避免覆盖 demo 数据中无点赞关系的初始计数。
INSERT INTO t_note_count (note_id, like_total, collect_total, comment_total)
SELECT l.note_id,
       SUM(CASE WHEN l.status = 1 THEN 1 ELSE 0 END),
       0,
       0
FROM t_note_like l
GROUP BY l.note_id
ON DUPLICATE KEY UPDATE like_total = VALUES(like_total);
