package com.quanxiaoha.xiaohashu.oss.biz.mps.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @description: MPS 转码任务参数
 **/
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class MpsTranscodeJob {

    private String inputBucket;

    private String inputLocation;

    private String inputObject;

    private String outputBucket;

    private String outputLocation;

    private String outputObject;

    private String pipelineId;

    private String templateId;

    private List<MpsOutputSpec> outputs;
}
