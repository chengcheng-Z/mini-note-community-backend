package com.quanxiaoha.xiaohashu.note.biz.model.vo;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @description: 查询笔记点赞用户
 **/
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class LikedUsersReqVO {

    @NotNull(message = "笔记 ID 不能为空")
    private Long noteId;
}
