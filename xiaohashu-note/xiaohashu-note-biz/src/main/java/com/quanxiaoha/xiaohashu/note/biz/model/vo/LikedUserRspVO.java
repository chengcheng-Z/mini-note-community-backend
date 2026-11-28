package com.quanxiaoha.xiaohashu.note.biz.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @description: 点赞用户
 **/
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class LikedUserRspVO {

    private Long userId;

    private String nickname;

    private String avatar;

    private Long likedAt;
}
