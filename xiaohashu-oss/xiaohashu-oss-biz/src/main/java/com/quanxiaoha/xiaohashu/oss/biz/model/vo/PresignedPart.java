package com.quanxiaoha.xiaohashu.oss.biz.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @description: 分片预签名信息（MinIO/S3 Multipart 使用）
 **/
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PresignedPart {

    private int partNumber;

    private String url;
}
