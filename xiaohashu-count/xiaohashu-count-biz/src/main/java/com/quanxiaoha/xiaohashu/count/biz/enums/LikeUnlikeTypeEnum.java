package com.quanxiaoha.xiaohashu.count.biz.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Objects;

/**
 * @description: 点赞、取消点赞类型
 **/
@Getter
@AllArgsConstructor
public enum LikeUnlikeTypeEnum {

    LIKE(1),

    UNLIKE(0),
    ;

    private final Integer code;

    public static LikeUnlikeTypeEnum valueOf(Integer code) {
        for (LikeUnlikeTypeEnum typeEnum : LikeUnlikeTypeEnum.values()) {
            if (Objects.equals(code, typeEnum.getCode())) {
                return typeEnum;
            }
        }
        return null;
    }
}
