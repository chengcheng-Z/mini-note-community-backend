package com.quanxiaoha.xiaohashu.oss.biz.enums;

/**
 * @description: 视频上传模式
 **/
public enum VideoUploadMode {

    /**
     * 阿里云 VOD：客户端拿 uploadAuth/uploadAddress 直传
     */
    VOD_AUTH,

    /**
     * MinIO：客户端拿每片预签名 URL 做 Multipart 上传
     */
    OSS_MULTIPART,

    /**
     * 预签名单次 PUT（MinIO 本地降级方案）
     */
    PRESIGNED_PUT
}
