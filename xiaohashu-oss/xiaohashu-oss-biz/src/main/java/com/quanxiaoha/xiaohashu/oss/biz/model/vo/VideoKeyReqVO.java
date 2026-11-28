package com.quanxiaoha.xiaohashu.oss.biz.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @description: 仅含 videoKey 的请求
 **/
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class VideoKeyReqVO {

    private String videoKey;
}
