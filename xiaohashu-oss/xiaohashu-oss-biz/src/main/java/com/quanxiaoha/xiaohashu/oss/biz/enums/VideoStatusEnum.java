package com.quanxiaoha.xiaohashu.oss.biz.enums;

import lombok.Getter;

import java.util.Arrays;

/**
 * @description: 视频媒资状态
 **/
@Getter
public enum VideoStatusEnum {

    INIT(0, "初始化"),
    UPLOADED(1, "已上传"),
    TRANSCODING(2, "转码中"),
    READY(3, "就绪"),
    FAILED(4, "失败");

    private final int code;
    private final String desc;

    VideoStatusEnum(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static VideoStatusEnum fromCode(Integer code) {
        if (code == null) {
            return null;
        }
        return Arrays.stream(values())
                .filter(item -> item.code == code)
                .findFirst()
                .orElse(null);
    }
}
