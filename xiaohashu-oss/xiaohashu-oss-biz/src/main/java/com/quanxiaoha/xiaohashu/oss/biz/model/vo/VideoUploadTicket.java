package com.quanxiaoha.xiaohashu.oss.biz.model.vo;

import com.quanxiaoha.xiaohashu.oss.biz.enums.VideoUploadMode;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @description: 视频上传凭证，兼容 VOD 直传与 S3 Multipart
 **/
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class VideoUploadTicket {

    private String videoKey;

    /**
     * 提供方标识，如 aliyun_vod / minio
     */
    private String provider;

    /**
     * 提供方媒资 ID，VOD 场景为 videoId
     */
    private String providerVideoId;

    private VideoUploadMode uploadMode;

    /**
     * VOD 直传凭证
     */
    private String uploadAuth;

    private String uploadAddress;

    /**
     * Multipart 每片预签名地址
     */
    private List<PresignedPart> parts;

    /**
     * Multipart 上传会话 ID，客户端需持久化以支持断点续传
     */
    private String uploadId;

    /**
     * 对象存储 objectKey（MinIO 场景）
     */
    private String objectKey;

    private long partSize;
}
