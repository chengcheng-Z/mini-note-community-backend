package com.quanxiaoha.xiaohashu.oss.biz.strategy.video.impl;

import com.quanxiaoha.xiaohashu.oss.biz.config.MinioProperties;
import com.quanxiaoha.xiaohashu.oss.biz.enums.VideoStatusEnum;
import com.quanxiaoha.xiaohashu.oss.biz.enums.VideoUploadMode;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.PresignedPart;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.UploadedPart;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.VideoAssetContext;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.VideoPlayRspVO;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.VideoPrepareCmd;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.VideoUploadTicket;
import com.quanxiaoha.xiaohashu.oss.biz.strategy.video.VideoStorageStrategy;
import io.minio.GetPresignedObjectUrlArgs;
import io.minio.MinioClient;
import io.minio.RemoveObjectArgs;
import io.minio.http.Method;

import java.util.List;
import java.util.Locale;

/**
 * @description: MinIO 视频存储策略（本地/无转码），采用预签名单次 PUT
 **/
public class MinioVideoStorageStrategy implements VideoStorageStrategy {

    private static final String PROVIDER = "minio";
    private static final String BUCKET = "xiaohashu";
    private static final int PRESIGN_EXPIRY_SECONDS = 3600;

    private final MinioClient minioClient;

    private final MinioClient presignClient;

    private final MinioProperties minioProperties;

    public MinioVideoStorageStrategy(MinioClient minioClient, MinioProperties minioProperties) {
        this(minioClient, minioClient, minioProperties);
    }

    public MinioVideoStorageStrategy(MinioClient minioClient,
                                     MinioClient presignClient,
                                     MinioProperties minioProperties) {
        this.minioClient = minioClient;
        this.presignClient = presignClient;
        this.minioProperties = minioProperties;
    }

    @Override
    public VideoUploadTicket initUpload(VideoPrepareCmd cmd) {
        String objectKey = buildObjectKey(cmd);
        String url = presignPut(objectKey);
        long fileSize = cmd.getFileSize() == null ? 0L : cmd.getFileSize();

        return VideoUploadTicket.builder()
                .videoKey(cmd.getVideoKey())
                .provider(PROVIDER)
                .providerVideoId(objectKey)
                .objectKey(objectKey)
                .uploadMode(VideoUploadMode.PRESIGNED_PUT)
                .parts(List.of(PresignedPart.builder().partNumber(1).url(url).build()))
                .partSize(fileSize)
                .build();
    }

    @Override
    public VideoUploadTicket refreshUpload(VideoAssetContext ctx, String uploadId) {
        String objectKey = resolveObjectKey(ctx);
        String url = presignPut(objectKey);

        return VideoUploadTicket.builder()
                .videoKey(ctx.getVideoKey())
                .provider(PROVIDER)
                .providerVideoId(objectKey)
                .objectKey(objectKey)
                .uploadMode(VideoUploadMode.PRESIGNED_PUT)
                .parts(List.of(PresignedPart.builder().partNumber(1).url(url).build()))
                .partSize(ctx.getSize() == null ? 0L : ctx.getSize())
                .build();
    }

    @Override
    public VideoStatusEnum completeUpload(VideoAssetContext ctx, String uploadId, List<UploadedPart> parts) {
        return VideoStatusEnum.READY;
    }

    @Override
    public VideoPlayRspVO getPlayInfo(VideoAssetContext ctx) {
        String objectKey = resolveObjectKey(ctx);
        String base = minioProperties.getPublicEndpoint();
        if (base == null || base.isBlank()) {
            base = minioProperties.getEndpoint();
        }
        if (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return VideoPlayRspVO.builder()
                .videoKey(ctx.getVideoKey())
                .playUrl(String.format("%s/%s/%s", base, BUCKET, objectKey))
                .build();
    }

    @Override
    public void delete(VideoAssetContext ctx) {
        String objectKey = resolveObjectKey(ctx);
        try {
            minioClient.removeObject(RemoveObjectArgs.builder()
                    .bucket(BUCKET)
                    .object(objectKey)
                    .build());
        } catch (Exception e) {
            throw new IllegalStateException("删除 MinIO 视频失败", e);
        }
    }

    private String presignPut(String objectKey) {
        try {
            return presignClient.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder()
                    .method(Method.PUT)
                    .bucket(BUCKET)
                    .object(objectKey)
                    .expiry(PRESIGN_EXPIRY_SECONDS)
                    .build());
        } catch (Exception e) {
            throw new IllegalStateException("生成 MinIO 上传地址失败", e);
        }
    }

    private String buildObjectKey(VideoPrepareCmd cmd) {
        return String.format("video/%d/%s%s", cmd.getUserId(),
                cmd.getVideoKey(), suffix(cmd.getFileName()));
    }

    private String resolveObjectKey(VideoAssetContext ctx) {
        if (ctx.getObjectKey() != null && !ctx.getObjectKey().isBlank()) {
            return ctx.getObjectKey();
        }
        return ctx.getProviderVideoId();
    }

    private String suffix(String fileName) {
        if (fileName == null) {
            return "";
        }
        int index = fileName.lastIndexOf('.');
        if (index < 0 || index == fileName.length() - 1) {
            return "";
        }
        return fileName.substring(index).toLowerCase(Locale.ROOT);
    }
}
