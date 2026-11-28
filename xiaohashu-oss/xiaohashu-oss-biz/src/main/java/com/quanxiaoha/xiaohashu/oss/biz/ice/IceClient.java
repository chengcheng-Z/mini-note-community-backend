package com.quanxiaoha.xiaohashu.oss.biz.ice;

import com.quanxiaoha.xiaohashu.oss.biz.mps.model.MpsTranscodeJob;

/**
 * @description: 智能媒体服务 IMS/ICE 客户端
 **/
public interface IceClient {

    /**
     * 提交转码任务，返回 ParentJobId
     */
    String submitTranscodeJob(MpsTranscodeJob job);

    /**
     * 查询转码任务
     */
    IceJobInfo queryJob(String parentJobId);
}
