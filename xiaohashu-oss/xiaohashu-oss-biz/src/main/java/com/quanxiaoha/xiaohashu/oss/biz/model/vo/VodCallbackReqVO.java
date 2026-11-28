package com.quanxiaoha.xiaohashu.oss.biz.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @description: VOD 转码回调（简化契约）
 **/
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class VodCallbackReqVO {

    /**
     * VOD VideoId
     */
    private String videoId;

    /**
     * 事件类型，如 TranscodeComplete
     */
    private String eventType;

    /**
     * 是否成功
     */
    private Boolean success;

    /**
     * 时长（秒）
     */
    private Long duration;

    private String coverUrl;

    private String errorMsg;
}
