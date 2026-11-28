package com.quanxiaoha.xiaohashu.oss.biz.vod.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @description: VOD 上传凭证
 **/
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class VodUploadCredential {

    private String videoId;

    private String uploadAuth;

    private String uploadAddress;
}
