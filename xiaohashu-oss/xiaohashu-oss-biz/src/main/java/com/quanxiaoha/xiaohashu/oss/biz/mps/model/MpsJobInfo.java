package com.quanxiaoha.xiaohashu.oss.biz.mps.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @description: MPS 任务信息
 **/
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class MpsJobInfo {

    private String jobId;

    /**
     * Submitted / Transcoding / TranscodeSuccess / TranscodeFail
     */
    private String state;

    private Long duration;

    private String coverUrl;
}
