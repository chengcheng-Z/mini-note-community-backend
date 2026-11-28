package com.quanxiaoha.xiaohashu.oss.biz.mps;

import com.quanxiaoha.xiaohashu.oss.biz.mps.model.MpsJobInfo;
import com.quanxiaoha.xiaohashu.oss.biz.mps.model.MpsTranscodeJob;

/**
 * @description: MPS 客户端，隔离 SDK 细节
 **/
public interface MpsClient {

    /**
     * 提交转码任务，返回 jobId
     */
    String submitTranscodeJob(MpsTranscodeJob job);

    /**
     * 查询任务状态
     */
    MpsJobInfo queryJob(String jobId);
}
