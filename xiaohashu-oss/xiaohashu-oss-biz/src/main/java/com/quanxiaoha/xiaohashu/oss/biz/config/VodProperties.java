package com.quanxiaoha.xiaohashu.oss.biz.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * @description: 阿里云 VOD 配置
 **/
@Data
@Component
@ConfigurationProperties(prefix = "aliyun.vod")
public class VodProperties {

    private String accessKeyId;

    private String accessKeySecret;

    private String regionId;

    /**
     * 转码模板组 ID
     */
    private String templateGroupId;

    /**
     * 播放加速域名
     */
    private String playbackDomain;

    /**
     * CDN URL 鉴权 Key
     */
    private String urlAuthKey;

    /**
     * 签名有效期（秒）
     */
    private long urlAuthExpireSeconds = 3600L;
}
