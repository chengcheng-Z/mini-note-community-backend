-- 视频媒资主表：业务 video_key 与阿里云 VOD videoId 的映射及转码状态
CREATE TABLE IF NOT EXISTS `t_video_asset` (
  `id`                bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
  `video_key`         varchar(64)  NOT NULL COMMENT '业务视频Key(对外)',
  `user_id`           bigint unsigned NOT NULL COMMENT '上传者',
  `provider`          varchar(16)  NOT NULL DEFAULT 'aliyun_vod' COMMENT '存储/转码提供方',
  `provider_video_id` varchar(64)  NOT NULL COMMENT 'VOD VideoId',
  `object_key`        varchar(255) DEFAULT NULL COMMENT '源文件对象Key',
  `status`            tinyint      NOT NULL DEFAULT 0 COMMENT '0初始化 1已上传 2转码中 3就绪 4失败',
  `duration`          int          DEFAULT NULL COMMENT '时长(秒)',
  `cover_url`         varchar(512) DEFAULT NULL COMMENT '封面图',
  `size`              bigint       DEFAULT NULL COMMENT '文件大小',
  `transcode_group`   varchar(64)  DEFAULT NULL COMMENT '转码模板组',
  `error_msg`         varchar(255) DEFAULT NULL COMMENT '失败原因',
  `create_time`       datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time`       datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `is_deleted`        bit(1)       NOT NULL DEFAULT b'0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_video_key` (`video_key`),
  UNIQUE KEY `uk_provider_video_id` (`provider`,`provider_video_id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='视频媒资表';
