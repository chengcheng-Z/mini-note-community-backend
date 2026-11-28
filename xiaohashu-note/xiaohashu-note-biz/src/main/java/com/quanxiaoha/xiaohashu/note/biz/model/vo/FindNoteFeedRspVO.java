package com.quanxiaoha.xiaohashu.note.biz.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class FindNoteFeedRspVO {

    private Long id;

    private Integer type;

    private String title;

    private String cover;

    private String videoUri;

    /**
     * 视频业务 Key，前端据此向后端换取播放凭证
     */
    private String videoKey;

    /**
     * 视频状态：3 表示就绪
     */
    private Integer videoStatus;

    private Integer videoDuration;

    private Creator creator;

    private Long likeCount;

    private Boolean liked;

    private LocalDateTime createTime;

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Builder
    public static class Creator {
        private Long id;
        private String nickName;
        private String avatar;
    }
}
