package com.quanxiaoha.xiaohashu.oss.biz.domain.dataobject;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * @description: 视频媒资 DO
 **/
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class VideoAssetDO {

    private Long id;

    private String videoKey;

    private Long userId;

    private String provider;

    private String providerVideoId;

    private String objectKey;

    private Integer status;

    private Long duration;

    private String coverUrl;

    private Long size;

    private String transcodeGroup;

    private String errorMsg;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    private Boolean isDeleted;
}
