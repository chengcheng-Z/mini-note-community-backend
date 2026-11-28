package com.quanxiaoha.xiaohashu.oss.biz.strategy.video.impl;

import com.aliyun.oss.HttpMethod;
import com.aliyun.oss.OSS;
import com.aliyun.oss.model.CompleteMultipartUploadRequest;
import com.aliyun.oss.model.GeneratePresignedUrlRequest;
import com.aliyun.oss.model.InitiateMultipartUploadRequest;
import com.aliyun.oss.model.InitiateMultipartUploadResult;
import com.aliyun.oss.model.ListPartsRequest;
import com.aliyun.oss.model.PartETag;
import com.aliyun.oss.model.PartListing;
import com.aliyun.oss.model.PartSummary;
import com.quanxiaoha.xiaohashu.oss.biz.config.MpsProperties;
import com.quanxiaoha.xiaohashu.oss.biz.enums.VideoStatusEnum;
import com.quanxiaoha.xiaohashu.oss.biz.enums.VideoUploadMode;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.PresignedPart;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.UploadedPart;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.VideoAssetContext;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.VideoPlayRspVO;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.VideoPrepareCmd;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.VideoUploadTicket;
import com.quanxiaoha.xiaohashu.oss.biz.ice.IceClient;
import com.quanxiaoha.xiaohashu.oss.biz.ice.IceJobInfo;
import com.quanxiaoha.xiaohashu.oss.biz.mps.model.MpsTranscodeJob;
import com.quanxiaoha.xiaohashu.oss.biz.strategy.video.VideoStorageStrategy;
import com.quanxiaoha.xiaohashu.oss.biz.vod.model.VideoStatusSnapshot;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

import java.net.URL;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * @description: 阿里云 OSS + MPS（智能媒体服务/媒体处理）视频策略
 **/
@Slf4j
public class AliyunMpsVideoStorageStrategy implements VideoStorageStrategy {

    private static final String PROVIDER = "aliyun_mps";

    private static final long MIN_PART_SIZE = 5L * 1024 * 1024;

    private static final int MAX_PARTS = 10000;

    private final IceClient iceClient;

    private final MpsProperties mpsProperties;

    private final OSS ossClient;

    public AliyunMpsVideoStorageStrategy(IceClient iceClient,
                                         MpsProperties mpsProperties,
                                         OSS ossClient) {
        this.iceClient = iceClient;
        this.mpsProperties = mpsProperties;
        this.ossClient = ossClient;
    }

    @Override
    public VideoUploadTicket initUpload(VideoPrepareCmd cmd) {
        String objectKey = buildInputObjectKey(cmd.getUserId(), cmd.getVideoKey(), suffix(cmd.getFileName()));
        long fileSize = cmd.getFileSize() == null ? 0L : cmd.getFileSize();
        long partSize = resolvePartSize(fileSize);
        int partCount = countParts(fileSize, partSize);

        InitiateMultipartUploadRequest request = new InitiateMultipartUploadRequest(
                mpsProperties.getBucket(), objectKey);
        InitiateMultipartUploadResult result = ossClient.initiateMultipartUpload(request);
        String uploadId = result.getUploadId();

        return VideoUploadTicket.builder()
                .videoKey(cmd.getVideoKey())
                .provider(PROVIDER)
                .providerVideoId(uploadId)
                .uploadMode(VideoUploadMode.OSS_MULTIPART)
                .uploadId(uploadId)
                .parts(presignParts(objectKey, uploadId, partCount))
                .objectKey(objectKey)
                .partSize(partSize)
                .build();
    }

    @Override
    public VideoUploadTicket refreshUpload(VideoAssetContext ctx, String uploadId) {
        String currentUploadId = StringUtils.defaultIfBlank(ctx.getProviderVideoId(), uploadId);

        if (StringUtils.isBlank(currentUploadId)) {
            throw new IllegalStateException("上传会话已失效，请重新上传");
        }

        long fileSize = ctx.getSize() == null ? 0L : ctx.getSize();
        long partSize = resolvePartSize(fileSize);
        int partCount = countParts(fileSize, partSize);

        return VideoUploadTicket.builder()
                .videoKey(ctx.getVideoKey())
                .provider(PROVIDER)
                .providerVideoId(currentUploadId)
                .uploadMode(VideoUploadMode.OSS_MULTIPART)
                .uploadId(currentUploadId)
                .parts(presignParts(ctx.getObjectKey(), currentUploadId, partCount))
                .objectKey(ctx.getObjectKey())
                .partSize(partSize)
                .build();
    }

    @Override
    public VideoStatusEnum completeUpload(VideoAssetContext ctx, String uploadId, List<UploadedPart> parts) {
        completeMultipart(ctx);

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

        String jobId = iceClient.submitTranscodeJob(job);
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
            IceJobInfo job = iceClient.queryJob(ctx.getProviderVideoId());
            VideoStatusEnum status = mapState(job.getStatus());

            if (status == null) {
                return null;
            }

            return VideoStatusSnapshot.builder()
                    .status(status)
                    .duration(job.getDuration())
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

    private void completeMultipart(VideoAssetContext ctx) {
        String uploadId = ctx.getProviderVideoId();

        if (StringUtils.isBlank(uploadId)) {
            throw new IllegalStateException("上传会话已失效，请重新上传");
        }

        PartListing listing = ossClient.listParts(new ListPartsRequest(
                mpsProperties.getBucket(), ctx.getObjectKey(), uploadId));
        List<PartSummary> uploadedParts = listing == null ? null : listing.getParts();

        if (uploadedParts == null || uploadedParts.isEmpty()) {
            throw new IllegalStateException("未检测到已上传分片");
        }

        List<PartETag> partETags = uploadedParts.stream()
                .map(part -> new PartETag(part.getPartNumber(), part.getETag()))
                .collect(java.util.stream.Collectors.toCollection(ArrayList::new));

        ossClient.completeMultipartUpload(new CompleteMultipartUploadRequest(
                mpsProperties.getBucket(), ctx.getObjectKey(), uploadId, partETags));
    }

    private List<PresignedPart> presignParts(String objectKey, String uploadId, int partCount) {
        List<PresignedPart> parts = new ArrayList<>(partCount);

        for (int partNumber = 1; partNumber <= partCount; partNumber++) {
            GeneratePresignedUrlRequest request = new GeneratePresignedUrlRequest(
                    mpsProperties.getBucket(), objectKey);
            request.setMethod(HttpMethod.PUT);
            request.setExpiration(expiration());
            request.setContentType("application/octet-stream");
            request.addQueryParameter("partNumber", String.valueOf(partNumber));
            request.addQueryParameter("uploadId", uploadId);

            parts.add(PresignedPart.builder()
                    .partNumber(partNumber)
                    .url(ossClient.generatePresignedUrl(request).toString())
                    .build());
        }

        return parts;
    }

    private long resolvePartSize(long fileSize) {
        long partSize = Math.max(MIN_PART_SIZE, mpsProperties.getPartSize());

        if (fileSize > 0) {
            while ((fileSize + partSize - 1) / partSize > MAX_PARTS) {
                partSize *= 2;
            }
        }

        return partSize;
    }

    private int countParts(long fileSize, long partSize) {
        if (fileSize <= 0) {
            return 1;
        }
        return (int) ((fileSize + partSize - 1) / partSize);
    }

    private String buildInputObjectKey(Long userId, String videoKey, String suffix) {
        return withTrailingSlash(mpsProperties.getInputPrefix()) + userId + "/" + videoKey + suffix;
    }

    private String buildOutputObjectKey(String videoKey) {
        return withTrailingSlash(mpsProperties.getOutputPrefix()) + videoKey
                + StringUtils.defaultIfBlank(mpsProperties.getOutputSuffix(), ".mp4");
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
            case "Success" -> VideoStatusEnum.READY;
            case "Failed" -> VideoStatusEnum.FAILED;
            case "Init", "Processing" -> VideoStatusEnum.TRANSCODING;
            default -> null;
        };
    }
}
