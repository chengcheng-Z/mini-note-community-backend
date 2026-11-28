package com.quanxiaoha.xiaohashu.oss.biz.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @description: 媒资上下文，供存储策略完成续传/完成/播放
 **/
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class VideoAssetContext {

    private String videoKey;

    private String provider;

    private String providerVideoId;

    private String objectKey;

    private Long size;

    private Long duration;

    private String coverUrl;
}
