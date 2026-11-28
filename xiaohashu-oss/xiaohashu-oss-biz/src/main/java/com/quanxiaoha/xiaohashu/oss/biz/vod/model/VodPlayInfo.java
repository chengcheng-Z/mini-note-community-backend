package com.quanxiaoha.xiaohashu.oss.biz.vod.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @description: VOD 播放信息
 **/
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class VodPlayInfo {

    private String playUrl;

    private String playAuth;
}
