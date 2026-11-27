package com.quanxiaoha.xiaohashu.count.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * @description: 通知计数服务：点赞、取消点赞
 **/
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class LikeUnlikeMqDTO {

    /**
     * 事件唯一标识，用于消费去重
     */
    private String eventId;

    /**
     * 操作用户
     */
    private Long userId;

    /**
     * 笔记 ID
     */
    private Long noteId;

    /**
     * 1：点赞 0：取消点赞
     */
    private Integer type;

    private LocalDateTime createTime;
}
