package com.quanxiaoha.xiaohashu.oss.biz.vod.model;

import com.quanxiaoha.xiaohashu.oss.biz.enums.VideoStatusEnum;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @description: 从云侧刷新到的视频状态
 **/
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class VideoStatusSnapshot {

    private VideoStatusEnum status;

    private Long duration;

    private String coverUrl;
}
