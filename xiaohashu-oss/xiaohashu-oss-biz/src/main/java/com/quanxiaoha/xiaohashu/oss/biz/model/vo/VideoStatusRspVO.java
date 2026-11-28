package com.quanxiaoha.xiaohashu.oss.biz.model.vo;

import com.quanxiaoha.xiaohashu.oss.biz.enums.VideoStatusEnum;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @description: 视频状态响应
 **/
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class VideoStatusRspVO {

    private String videoKey;

    private VideoStatusEnum status;

    private Long duration;

    private String coverUrl;
}
