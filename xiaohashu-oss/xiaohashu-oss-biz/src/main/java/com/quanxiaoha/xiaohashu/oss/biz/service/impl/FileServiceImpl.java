package com.quanxiaoha.xiaohashu.oss.biz.service.impl;

import com.quanxiaoha.framework.common.response.Response;
import com.quanxiaoha.xiaohashu.oss.biz.service.FileService;
import com.quanxiaoha.xiaohashu.oss.biz.strategy.FileStrategy;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
@Slf4j
public class FileServiceImpl implements FileService {

    @Resource
    private FileStrategy fileStrategy;

    @Value("${storage.type:minio}")
    private String storageType;

    private static final String MINIOBUCKET_NAME = "xiaohashu";
    private static final String ALIYUNBUCKET_NAME = "xiaohashu-cheng";

    @Override
    public Response<?> uploadFile(MultipartFile file) {
        String bucketName = "aliyun".equalsIgnoreCase(storageType)
                ? ALIYUNBUCKET_NAME
                : MINIOBUCKET_NAME;
        String url = fileStrategy.uploadFile(file, bucketName);
        return Response.success(url);
    }
}