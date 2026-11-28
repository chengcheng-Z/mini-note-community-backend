package com.quanxiaoha.xiaohashu.oss.biz.config;

import lombok.Data;
import org.apache.commons.lang3.StringUtils;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * @description: 阿里云 MPS（智能媒体服务/媒体处理）配置
 **/
@Data
@Component
@ConfigurationProperties(prefix = "aliyun.mps")
public class MpsProperties {

    private String accessKeyId = "disabled";

    private String accessKeySecret = "disabled";

    private String regionId = "cn-beijing";

    /**
     * IMS/ICE 服务接入点
     */
    private String endpoint = "ice.cn-beijing.aliyuncs.com";

    /**
     * MPS 管道 ID（IMS 不需要，保留兼容）
     */
    private String pipelineId;

    /**
     * 转码模板 ID
     */
    private String templateId;

    /**
     * OSS endpoint，如 oss-cn-beijing.aliyuncs.com
     */
    private String ossEndpoint = "oss-cn-beijing.aliyuncs.com";

    /**
     * 原片和转码产物使用的 bucket
     */
    private String bucket = "mumubucket260303";

    /**
     * MPS 的 OSS location，如 oss-cn-beijing
     */
    private String outputLocation = "oss-cn-beijing";

    /**
     * 原片 objectKey 前缀
     */
    private String inputPrefix = "video/";

    /**
     * 转码产物 objectKey 前缀
     */
    private String outputPrefix = "transcoded/";

    /**
     * 转码产物后缀：mp4 用 .mp4，HLS 用 .m3u8
     */
    private String outputSuffix = ".mp4";

    /**
     * 播放域名，如 CDN 域名；为空时使用 OSS 域名
     */
    private String playBaseUrl;

    /**
     * bucket 是否私有；私有则播放地址使用 OSS 预签名 GET
     */
    private boolean privateBucket = false;

    private long presignExpireSeconds = 3600L;

    /**
     * 分片大小，默认 5MB
     */
    private long partSize = 10L * 1024 * 1024;

    /**
     * 单视频最大大小，默认 5GB
     */
    private long maxVideoSize = 5L * 1024 * 1024 * 1024;

    /**
     * 多码率模板，格式：480P:S00000001-200010,720P:S00000001-200020,1080P:S00000001-200030
     */
    private String templates = "480P:S00000001-200010,720P:S00000001-200020,1080P:S00000001-200030";

    public List<MpsQuality> getQualityList() {
        List<MpsQuality> qualities = new ArrayList<>();

        if (StringUtils.isNotBlank(templates)) {
            for (String item : templates.split(",")) {
                String[] pair = item.split(":", 2);
                if (pair.length == 2
                        && StringUtils.isNotBlank(pair[0])
                        && StringUtils.isNotBlank(pair[1])) {
                    qualities.add(new MpsQuality(pair[0].trim(), pair[1].trim()));
                }
            }
        }

        if (qualities.isEmpty() && StringUtils.isNotBlank(templateId)) {
            qualities.add(new MpsQuality("720P", templateId));
        }

        return qualities;
    }
}
