package com.quanxiaoha.xiaohashu.oss.biz.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @description: 视频上传初始化请求
 **/
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class VideoUploadInitReqVO {

    private String fileName;

    private Long fileSize;

    private String contentType;

    private String fileHash;
}
