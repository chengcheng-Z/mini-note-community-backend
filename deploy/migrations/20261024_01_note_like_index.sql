-- 笔记点赞按 note_id 批量查询/统计的索引
ALTER TABLE t_note_like ADD INDEX idx_note_id (note_id);
