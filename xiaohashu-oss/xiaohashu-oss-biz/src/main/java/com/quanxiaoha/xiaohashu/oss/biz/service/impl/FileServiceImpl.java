package com.quanxiaoha.xiaohashu.oss.biz.service.impl;

import com.google.common.base.Preconditions;
import com.quanxiaoha.framework.biz.context.holder.LoginUserContextHolder;
import com.quanxiaoha.framework.common.response.Response;
import com.quanxiaoha.xiaohashu.oss.biz.model.FileUploadResult;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.VideoUploadRspVO;
import com.quanxiaoha.xiaohashu.oss.biz.service.FileService;
import com.quanxiaoha.xiaohashu.oss.biz.strategy.FileStrategy;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Service
@Slf4j
public class FileServiceImpl implements FileService {

    @Resource
    private FileStrategy fileStrategy;

    @Value("${file.storage.type:minio}")
    private String storageType;

    private static final String MINIOBUCKET_NAME = "xiaohashu";
    private static final String ALIYUNBUCKET_NAME = "xiaohashu-cheng";

    private static final long MAX_VIDEO_SIZE = 5L * 1024 * 1024 * 1024;
    private static final Set<String> VIDEO_SUFFIXES = Set.of(".mp4", ".webm", ".mov", ".m4v");

    @Override
    public Response<?> uploadFile(MultipartFile file) {
        String objectKey = buildRandomObjectKey(file);
        FileUploadResult result = fileStrategy.uploadFile(file, resolveBucketName(), objectKey);
        return Response.success(result.getUrl());
    }

    @Override
    public Response<VideoUploadRspVO> uploadVideo(MultipartFile file) {
        Long userId = LoginUserContextHolder.getUserId();
        Preconditions.checkArgument(Objects.nonNull(userId), "请先登录");

        validateVideo(file);

        String suffix = getSuffix(file);
        String objectKey = String.format("video/%d/%s%s", userId,
                UUID.randomUUID().toString().replace("-", ""), suffix);

        FileUploadResult result = fileStrategy.uploadFile(file, resolveBucketName(), objectKey);

        return Response.success(VideoUploadRspVO.builder()
                .videoKey(result.getObjectKey())
                .build());
    }

    private void validateVideo(MultipartFile file) {
        Preconditions.checkArgument(Objects.nonNull(file) && file.getSize() > 0, "视频不能为空");
        Preconditions.checkArgument(file.getSize() <= MAX_VIDEO_SIZE, "视频不能超过 5GB");

        String contentType = file.getContentType();
        Preconditions.checkArgument(StringUtils.isNotBlank(contentType)
                && contentType.toLowerCase(Locale.ROOT).startsWith("video/"), "仅支持视频文件");

        String suffix = getSuffix(file);
        Preconditions.checkArgument(StringUtils.isNotBlank(suffix)
                && VIDEO_SUFFIXES.contains(suffix), "仅支持 mp4/webm/mov/m4v 视频");
    }

    private String buildRandomObjectKey(MultipartFile file) {
        return UUID.randomUUID().toString().replace("-", "") + getSuffix(file);
    }

    private String getSuffix(MultipartFile file) {
        String originalFilename = file.getOriginalFilename();
        if (StringUtils.isBlank(originalFilename)) {
            return "";
        }

        int index = originalFilename.lastIndexOf('.');
        if (index < 0 || index == originalFilename.length() - 1) {
            return "";
        }

        return originalFilename.substring(index).toLowerCase(Locale.ROOT);
    }

    private String resolveBucketName() {
        return "aliyun".equalsIgnoreCase(storageType)
                ? ALIYUNBUCKET_NAME
                : MINIOBUCKET_NAME;
    }
}
