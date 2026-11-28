package com.quanxiaoha.xiaohashu.oss.biz.vod.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @description: VOD 视频信息
 **/
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class VodVideoInfo {

    private String videoId;

    /**
     * VOD 侧状态，如 Uploading/Normal/Transcoding
     */
    private String status;

    /**
     * 时长（秒）
     */
    private Long duration;

    private String coverUrl;
}
