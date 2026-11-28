package com.quanxiaoha.xiaohashu.oss.biz.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @description: 文件上传结果
 **/
@Data
@AllArgsConstructor
@NoArgsConstructor
public class FileUploadResult {

    /**
     * 对象存储中的 key，如 video/1/xxx.mp4
     */
    private String objectKey;

    /**
     * 访问地址
     */
    private String url;
}
