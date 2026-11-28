package com.quanxiaoha.xiaohashu.oss.biz.strategy.video.impl;

import com.quanxiaoha.xiaohashu.oss.biz.config.VodProperties;
import com.quanxiaoha.xiaohashu.oss.biz.enums.VideoStatusEnum;
import com.quanxiaoha.xiaohashu.oss.biz.enums.VideoUploadMode;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.UploadedPart;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.VideoAssetContext;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.VideoPlayRspVO;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.VideoPrepareCmd;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.VideoUploadTicket;
import com.quanxiaoha.xiaohashu.oss.biz.strategy.video.VideoStorageStrategy;
import com.quanxiaoha.xiaohashu.oss.biz.vod.VodClient;
import com.quanxiaoha.xiaohashu.oss.biz.vod.model.VodPlayInfo;
import com.quanxiaoha.xiaohashu.oss.biz.vod.model.VodUploadCredential;

import java.time.Instant;
import java.util.List;

/**
 * @description: 阿里云 VOD 视频策略（直传+云转码）
 **/
public class AliyunVodVideoStorageStrategy implements VideoStorageStrategy {

    private static final String PROVIDER = "aliyun_vod";

    private final VodClient vodClient;

    private final VodProperties vodProperties;

    public AliyunVodVideoStorageStrategy(VodClient vodClient, VodProperties vodProperties) {
        this.vodClient = vodClient;
        this.vodProperties = vodProperties;
    }

    @Override
    public VideoUploadTicket initUpload(VideoPrepareCmd cmd) {
        long fileSize = cmd.getFileSize() == null ? 0L : cmd.getFileSize();
        VodUploadCredential credential = vodClient.createUploadVideo(
                cmd.getFileName(), cmd.getFileName(), fileSize);

        return VideoUploadTicket.builder()
                .videoKey(cmd.getVideoKey())
                .provider(PROVIDER)
                .providerVideoId(credential.getVideoId())
                .uploadMode(VideoUploadMode.VOD_AUTH)
                .uploadAuth(credential.getUploadAuth())
                .uploadAddress(credential.getUploadAddress())
                .build();
    }

    @Override
    public VideoUploadTicket refreshUpload(VideoAssetContext ctx, String uploadId) {
        VodUploadCredential credential = vodClient.refreshUploadVideo(ctx.getProviderVideoId());

        return VideoUploadTicket.builder()
                .videoKey(ctx.getVideoKey())
                .provider(PROVIDER)
                .providerVideoId(credential.getVideoId())
                .uploadMode(VideoUploadMode.VOD_AUTH)
                .uploadAuth(credential.getUploadAuth())
                .uploadAddress(credential.getUploadAddress())
                .build();
    }

    @Override
    public VideoStatusEnum completeUpload(VideoAssetContext ctx, String uploadId, List<UploadedPart> parts) {
        vodClient.submitTranscode(ctx.getProviderVideoId(), vodProperties.getTemplateGroupId());
        return VideoStatusEnum.TRANSCODING;
    }

    @Override
    public VideoPlayRspVO getPlayInfo(VideoAssetContext ctx) {
        VodPlayInfo playInfo = vodClient.getPlayInfo(ctx.getProviderVideoId());
        return VideoPlayRspVO.builder()
                .videoKey(ctx.getVideoKey())
                .playUrl(playInfo.getPlayUrl())
                .expireAt(Instant.now().getEpochSecond() + vodProperties.getUrlAuthExpireSeconds())
                .build();
    }

    @Override
    public void delete(VideoAssetContext ctx) {
        // VOD 媒资删除走控制台/后续接入 DeleteVideo，当前不做物理删除
    }
}
