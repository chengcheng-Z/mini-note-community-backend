package com.quanxiaoha.xiaohashu.note.biz.util;

import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * @description: 生成视频播放地址
 **/
@Component
public class VideoUrlBuilder {

    @Value("${media.public-base-url:/media/}")
    private String publicBaseUrl;

    public String build(String videoKey, String legacyVideoUri) {
        if (StringUtils.isBlank(videoKey)) {
            return legacyVideoUri;
        }

        if (videoKey.startsWith("http://") || videoKey.startsWith("https://")) {
            return videoKey;
        }

        String base = publicBaseUrl.endsWith("/") ? publicBaseUrl : publicBaseUrl + "/";
        String key = videoKey.startsWith("/") ? videoKey.substring(1) : videoKey;
        return base + key;
    }
}
