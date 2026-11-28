package com.quanxiaoha.xiaohashu.oss.biz.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @description: 视频上传预处理参数
 **/
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class VideoPrepareCmd {

    /**
     * 业务视频 Key，由服务层生成后回填
     */
    private String videoKey;

    private Long userId;

    private String fileName;

    private Long fileSize;

    private String contentType;

    /**
     * 文件指纹，用于断点续传匹配
     */
    private String fileHash;
}
