package com.quanxiaoha.xiaohashu.oss.biz.config;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @description: 一个清晰度对应的 MPS 模板
 **/
@Data
@AllArgsConstructor
@NoArgsConstructor
public class MpsQuality {

    private String name;

    private String templateId;
}
