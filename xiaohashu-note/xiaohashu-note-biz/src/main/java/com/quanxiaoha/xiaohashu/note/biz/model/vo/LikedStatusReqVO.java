package com.quanxiaoha.xiaohashu.note.biz.model.vo;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class LikedStatusReqVO {

    @NotNull(message = "笔记 ID 集合不能为空")
    @Size(min = 1, max = 50, message = "笔记 ID 集合大小必须在 1 到 50 之间")
    private List<Long> noteIds;
}
