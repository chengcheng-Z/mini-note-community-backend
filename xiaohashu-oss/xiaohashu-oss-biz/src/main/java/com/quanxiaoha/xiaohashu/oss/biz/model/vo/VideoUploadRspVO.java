package com.quanxiaoha.xiaohashu.oss.biz.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @description: 视频上传响应
 **/
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class VideoUploadRspVO {

    /**
     * 视频对象 Key，发布笔记时提交给后端
     */
    private String videoKey;
}
