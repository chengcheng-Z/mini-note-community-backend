package com.quanxiaoha.xiaohashu.oss.biz.vod;

import com.quanxiaoha.xiaohashu.oss.biz.vod.model.VodPlayInfo;
import com.quanxiaoha.xiaohashu.oss.biz.vod.model.VodUploadCredential;
import com.quanxiaoha.xiaohashu.oss.biz.vod.model.VodVideoInfo;

/**
 * @description: 阿里云 VOD 客户端，隔离 SDK 细节以便单测替换
 **/
public interface VodClient {

    /**
     * 创建上传凭证
     */
    VodUploadCredential createUploadVideo(String title, String fileName, long fileSize);

    /**
     * 续签上传凭证（断点续传时使用）
     */
    VodUploadCredential refreshUploadVideo(String videoId);

    /**
     * 查询视频信息
     */
    VodVideoInfo getVideoInfo(String videoId);

    /**
     * 获取播放信息
     */
    VodPlayInfo getPlayInfo(String videoId);

    /**
     * 提交转码任务
     */
    void submitTranscode(String videoId, String templateGroupId);
}
