package com.quanxiaoha.xiaohashu.oss.biz.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @description: 视频播放响应
 **/
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class VideoPlayRspVO {

    private String videoKey;

    /**
     * 签名后的播放地址（m3u8）
     */
    private String playUrl;

    /**
     * 多清晰度播放地址
     */
    private List<VideoPlaySource> sources;

    /**
     * 阿里云播放凭证（可选）
     */
    private String playAuth;

    /**
     * 过期时间（epoch 秒）
     */
    private Long expireAt;
}
