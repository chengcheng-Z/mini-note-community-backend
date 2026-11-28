package com.quanxiaoha.xiaohashu.oss.biz.mps.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @description: MPS 单个输出规格
 **/
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class MpsOutputSpec {

    private String quality;

    private String templateId;

    private String outputObject;
}
