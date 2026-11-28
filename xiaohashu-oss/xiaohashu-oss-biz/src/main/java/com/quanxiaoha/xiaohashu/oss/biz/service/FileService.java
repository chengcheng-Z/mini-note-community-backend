package com.quanxiaoha.xiaohashu.oss.biz.service;

import com.quanxiaoha.framework.common.response.Response;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.VideoUploadRspVO;
import org.springframework.web.multipart.MultipartFile;

public interface FileService {

    /**
     * 上传图片等普通文件，返回访问 URL
     */
    Response<?> uploadFile(MultipartFile file);

    /**
     * 上传视频，返回对象 Key 和可预览地址
     */
    Response<VideoUploadRspVO> uploadVideo(MultipartFile file);
}
