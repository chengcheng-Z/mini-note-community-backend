package com.quanxiaoha.xiaohashu.oss.biz.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @description: 视频上传完成请求
 **/
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class VideoUploadCompleteReqVO {

    private String videoKey;

    /**
     * Multipart 上传会话 ID（VOD 可为空）
     */
    private String uploadId;

    private List<UploadedPart> parts;
}
