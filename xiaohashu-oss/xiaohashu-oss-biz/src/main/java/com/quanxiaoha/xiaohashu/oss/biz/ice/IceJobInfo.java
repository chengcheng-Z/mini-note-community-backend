package com.quanxiaoha.xiaohashu.oss.biz.ice;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @description: IMS/ICE 转码任务信息
 **/
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class IceJobInfo {

    private String parentJobId;

    /**
     * Init / Processing / Success / Failed
     */
    private String status;

    private String outputUrl;

    private Long duration;
}
