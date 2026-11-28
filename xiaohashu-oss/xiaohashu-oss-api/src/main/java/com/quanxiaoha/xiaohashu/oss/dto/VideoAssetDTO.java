package com.quanxiaoha.xiaohashu.oss.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @description: 视频媒资信息（供下游 RPC 使用）
 **/
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class VideoAssetDTO {

    public static final int STATUS_INIT = 0;
    public static final int STATUS_UPLOADED = 1;
    public static final int STATUS_TRANSCODING = 2;
    public static final int STATUS_READY = 3;
    public static final int STATUS_FAILED = 4;

    private String videoKey;

    private Long userId;

    private Integer status;

    private Long duration;

    private String coverUrl;

    private String providerVideoId;
}
