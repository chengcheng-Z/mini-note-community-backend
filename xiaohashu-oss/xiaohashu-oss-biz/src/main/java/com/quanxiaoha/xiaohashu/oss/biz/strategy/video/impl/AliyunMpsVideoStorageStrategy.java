package com.quanxiaoha.xiaohashu.oss.biz.strategy.video.impl;

import com.aliyun.oss.HttpMethod;
import com.aliyun.oss.OSS;
import com.aliyun.oss.model.GeneratePresignedUrlRequest;
import com.quanxiaoha.xiaohashu.oss.biz.config.MpsProperties;
import com.quanxiaoha.xiaohashu.oss.biz.enums.VideoStatusEnum;
import com.quanxiaoha.xiaohashu.oss.biz.enums.VideoUploadMode;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.PresignedPart;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.UploadedPart;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.VideoAssetContext;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.VideoPlayRspVO;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.VideoPrepareCmd;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.VideoUploadTicket;
import com.quanxiaoha.xiaohashu.oss.biz.mps.MpsClient;
import com.quanxiaoha.xiaohashu.oss.biz.mps.model.MpsJobInfo;
import com.quanxiaoha.xiaohashu.oss.biz.mps.model.MpsTranscodeJob;
import com.quanxiaoha.xiaohashu.oss.biz.strategy.video.VideoStorageStrategy;
import com.quanxiaoha.xiaohashu.oss.biz.vod.model.VideoStatusSnapshot;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

import java.net.URL;
import java.util.Date;
import java.util.List;

/**
 * @description: 阿里云 OSS + MPS（智能媒体服务/媒体处理）视频策略
 **/
@Slf4j
public class AliyunMpsVideoStorageStrategy implements VideoStorageStrategy {

    private static final String PROVIDER = "aliyun_mps";

    private final MpsClient mpsClient;

    private final MpsProperties mpsProperties;

    private final OSS ossClient;

    public AliyunMpsVideoStorageStrategy(MpsClient mpsClient,
                                         MpsProperties mpsProperties,
                                         OSS ossClient) {
        this.mpsClient = mpsClient;
        this.mpsProperties = mpsProperties;
        this.ossClient = ossClient;
    }

    @Override
    public VideoUploadTicket initUpload(VideoPrepareCmd cmd) {
        String objectKey = buildInputObjectKey(cmd.getUserId(), cmd.getVideoKey(), suffix(cmd.getFileName()));
        String uploadUrl = presignPut(objectKey);

        return VideoUploadTicket.builder()
                .videoKey(cmd.getVideoKey())
                .provider(PROVIDER)
                .providerVideoId(objectKey)
                .uploadMode(VideoUploadMode.PRESIGNED_PUT)
                .parts(List.of(PresignedPart.builder()
                        .partNumber(1)
                        .url(uploadUrl)
                        .build()))
                .objectKey(objectKey)
                .partSize(cmd.getFileSize() == null ? 0L : cmd.getFileSize())
                .build();
    }

    @Override
    public VideoUploadTicket refreshUpload(VideoAssetContext ctx, String uploadId) {
        String objectKey = ctx.getObjectKey();
        String uploadUrl = presignPut(objectKey);

        return VideoUploadTicket.builder()
                .videoKey(ctx.getVideoKey())
                .provider(PROVIDER)
                .providerVideoId(ctx.getProviderVideoId())
                .uploadMode(VideoUploadMode.PRESIGNED_PUT)
                .parts(List.of(PresignedPart.builder()
                        .partNumber(1)
                        .url(uploadUrl)
                        .build()))
                .objectKey(objectKey)
                .partSize(ctx.getSize() == null ? 0L : ctx.getSize())
                .build();
    }

    @Override
    public VideoStatusEnum completeUpload(VideoAssetContext ctx, String uploadId, List<UploadedPart> parts) {
        String outputObjectKey = buildOutputObjectKey(ctx.getVideoKey());

        MpsTranscodeJob job = MpsTranscodeJob.builder()
                .inputBucket(mpsProperties.getBucket())
                .inputLocation(mpsProperties.getOutputLocation())
                .inputObject(ctx.getObjectKey())
                .outputBucket(mpsProperties.getBucket())
                .outputLocation(mpsProperties.getOutputLocation())
                .outputObject(outputObjectKey)
                .pipelineId(mpsProperties.getPipelineId())
                .templateId(mpsProperties.getTemplateId())
                .build();

        String jobId = mpsClient.submitTranscodeJob(job);
        ctx.setProviderVideoId(jobId);

        log.info("==> MPS 转码已提交, videoKey: {}, jobId: {}, output: {}",
                ctx.getVideoKey(), jobId, outputObjectKey);
        return VideoStatusEnum.TRANSCODING;
    }

    @Override
    public VideoStatusSnapshot refreshStatus(VideoAssetContext ctx) {
        if (StringUtils.isBlank(ctx.getProviderVideoId())) {
            return null;
        }

        try {
            MpsJobInfo job = mpsClient.queryJob(ctx.getProviderVideoId());
            VideoStatusEnum status = mapState(job.getState());

            if (status == null) {
                return null;
            }

            return VideoStatusSnapshot.builder()
                    .status(status)
                    .duration(job.getDuration())
                    .coverUrl(job.getCoverUrl())
                    .build();
        } catch (Exception e) {
            log.warn("刷新 MPS 状态失败, jobId: {}", ctx.getProviderVideoId(), e);
            return null;
        }
    }

    @Override
    public VideoPlayRspVO getPlayInfo(VideoAssetContext ctx) {
        String outputObjectKey = buildOutputObjectKey(ctx.getVideoKey());

        String playUrl;
        if (mpsProperties.isPrivateBucket()) {
            GeneratePresignedUrlRequest request = new GeneratePresignedUrlRequest(
                    mpsProperties.getBucket(), outputObjectKey);
            request.setExpiration(expiration());
            URL url = ossClient.generatePresignedUrl(request);
            playUrl = url.toString();
        } else {
            playUrl = playBaseUrl() + outputObjectKey;
        }

        return VideoPlayRspVO.builder()
                .videoKey(ctx.getVideoKey())
                .playUrl(playUrl)
                .expireAt(expiration().getTime() / 1000)
                .build();
    }

    @Override
    public void delete(VideoAssetContext ctx) {
        try {
            if (StringUtils.isNotBlank(ctx.getObjectKey())) {
                ossClient.deleteObject(mpsProperties.getBucket(), ctx.getObjectKey());
            }
            ossClient.deleteObject(mpsProperties.getBucket(), buildOutputObjectKey(ctx.getVideoKey()));
        } catch (Exception e) {
            log.warn("删除 OSS 视频失败, videoKey: {}", ctx.getVideoKey(), e);
        }
    }

    private String buildInputObjectKey(Long userId, String videoKey, String suffix) {
        return withTrailingSlash(mpsProperties.getInputPrefix()) + userId + "/" + videoKey + suffix;
    }

    private String buildOutputObjectKey(String videoKey) {
        return withTrailingSlash(mpsProperties.getOutputPrefix()) + videoKey
                + StringUtils.defaultIfBlank(mpsProperties.getOutputSuffix(), ".mp4");
    }

    private String presignPut(String objectKey) {
        GeneratePresignedUrlRequest request = new GeneratePresignedUrlRequest(
                mpsProperties.getBucket(), objectKey);
        request.setMethod(HttpMethod.PUT);
        request.setExpiration(expiration());
        return ossClient.generatePresignedUrl(request).toString();
    }

    private Date expiration() {
        return new Date(System.currentTimeMillis() + mpsProperties.getPresignExpireSeconds() * 1000);
    }

    private String playBaseUrl() {
        String base = mpsProperties.getPlayBaseUrl();

        if (StringUtils.isBlank(base)) {
            base = "https://" + mpsProperties.getBucket() + "." + mpsProperties.getOssEndpoint() + "/";
        }

        return withTrailingSlash(base);
    }

    private String withTrailingSlash(String value) {
        if (StringUtils.isBlank(value)) {
            return "";
        }
        return value.endsWith("/") ? value : value + "/";
    }

    private String suffix(String fileName) {
        if (StringUtils.isBlank(fileName)) {
            return ".mp4";
        }

        int index = fileName.lastIndexOf('.');
        if (index < 0 || index == fileName.length() - 1) {
            return ".mp4";
        }

        String suffix = fileName.substring(index).toLowerCase();
        return suffix.length() <= 5 ? suffix : ".mp4";
    }

    private VideoStatusEnum mapState(String state) {
        if (state == null) {
            return null;
        }

        return switch (state) {
            case "TranscodeSuccess" -> VideoStatusEnum.READY;
            case "TranscodeFail", "TranscodeCancelled" -> VideoStatusEnum.FAILED;
            case "Submitted", "Transcoding", "Analyzing" -> VideoStatusEnum.TRANSCODING;
            default -> null;
        };
    }
}
