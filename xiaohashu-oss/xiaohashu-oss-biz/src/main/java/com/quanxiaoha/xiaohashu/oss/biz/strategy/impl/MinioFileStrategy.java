package com.quanxiaoha.xiaohashu.oss.biz.strategy.impl;

import com.quanxiaoha.xiaohashu.oss.biz.config.MinioProperties;
import com.quanxiaoha.xiaohashu.oss.biz.model.FileUploadResult;
import com.quanxiaoha.xiaohashu.oss.biz.strategy.FileStrategy;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import jakarta.annotation.Resource;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.multipart.MultipartFile;

@Slf4j
public class MinioFileStrategy implements FileStrategy {

    @Resource
    private MinioProperties minioProperties;

    @Resource
    private MinioClient minioClient;

    @Override
    @SneakyThrows
    public FileUploadResult uploadFile(MultipartFile file, String bucketName, String objectKey) {
        log.info("## 上传文件至 Minio ...");

        if (file == null || file.getSize() == 0) {
            log.error("==>上传文件异常：文件大小为空..");
            throw new RuntimeException("文件大小为空");
        }

        log.info("==> 开始上传文件至 Minio, ObjectName: {}", objectKey);

        minioClient.putObject(PutObjectArgs.builder()
                .bucket(bucketName)
                .object(objectKey)
                .stream(file.getInputStream(), file.getSize(), -1)
                .contentType(file.getContentType())
                .build());

        String publicEndpoint = minioProperties.getPublicEndpoint();
        if (publicEndpoint == null || publicEndpoint.isBlank()) {
            publicEndpoint = minioProperties.getEndpoint();
        }
        if (publicEndpoint.endsWith("/")) {
            publicEndpoint = publicEndpoint.substring(0, publicEndpoint.length() - 1);
        }

        String url = String.format("%s/%s/%s", publicEndpoint, bucketName, objectKey);
        log.info("==> 上传文件至 Minio 成功，访问路径: {}", url);
        return new FileUploadResult(objectKey, url);
    }
}
