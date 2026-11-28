-- 视频笔记改为存储对象 Key，播放地址在读取时生成
ALTER TABLE t_note
  ADD COLUMN video_key VARCHAR(255) DEFAULT NULL COMMENT '视频对象 Key' AFTER video_uri;
