package com.quanxiaoha.xiaohashu.oss.biz.util;

import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * @description: 视频业务 Key 生成器
 **/
@Component
public class VideoKeyGenerator {

    public String generate(Long userId) {
        return "v_" + UUID.randomUUID().toString().replace("-", "");
    }
}
