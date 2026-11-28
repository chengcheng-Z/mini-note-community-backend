package com.quanxiaoha.xiaohashu.oss.biz.strategy;

import com.quanxiaoha.xiaohashu.oss.biz.model.FileUploadResult;
import org.springframework.web.multipart.MultipartFile;

public interface FileStrategy {

    /**
     * 文件上传
     *
     * @param file       文件
     * @param bucketName 桶名称
     * @param objectKey  对象 Key
     * @return 上传结果
     */
    FileUploadResult uploadFile(MultipartFile file, String bucketName, String objectKey);
}
