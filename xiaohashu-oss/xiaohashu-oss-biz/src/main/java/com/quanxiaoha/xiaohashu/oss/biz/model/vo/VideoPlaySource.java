package com.quanxiaoha.xiaohashu.oss.biz.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @description: 视频清晰度地址
 **/
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class VideoPlaySource {

    private String quality;

    private String playUrl;
}
