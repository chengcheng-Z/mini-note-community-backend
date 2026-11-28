package com.quanxiaoha.xiaohashu.oss.biz.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @description: 已完成分片信息
 **/
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class UploadedPart {

    private int partNumber;

    private String etag;
}
