package com.quanxiaoha.xiaohashu.oss.biz.ice;

import com.aliyun.ice20201109.Client;
import com.aliyun.ice20201109.models.GetTranscodeJobRequest;
import com.aliyun.ice20201109.models.GetTranscodeJobResponse;
import com.aliyun.ice20201109.models.GetTranscodeJobResponseBody.GetTranscodeJobResponseBodyTranscodeParentJob;
import com.aliyun.ice20201109.models.GetTranscodeJobResponseBody.GetTranscodeJobResponseBodyTranscodeParentJobTranscodeJobList;
import com.aliyun.ice20201109.models.GetTranscodeJobResponseBody.GetTranscodeJobResponseBodyTranscodeParentJobTranscodeJobListOutFileMetaFileBasicInfo;
import com.aliyun.ice20201109.models.SubmitTranscodeJobRequest;
import com.aliyun.ice20201109.models.SubmitTranscodeJobResponse;
import com.quanxiaoha.xiaohashu.oss.biz.mps.model.MpsOutputSpec;
import com.quanxiaoha.xiaohashu.oss.biz.mps.model.MpsTranscodeJob;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * @description: 阿里云智能媒体服务 IMS/ICE 客户端
 **/
@Slf4j
public class AliyunIceClient implements IceClient {

    private final Client client;

    public AliyunIceClient(Client client) {
        this.client = client;
    }

    @Override
    public String submitTranscodeJob(MpsTranscodeJob job) {
        String inputUrl = String.format("oss://%s/%s", job.getInputBucket(), job.getInputObject());
        String outputUrl = String.format("oss://%s/%s", job.getOutputBucket(), job.getOutputObject());

        SubmitTranscodeJobRequest request = new SubmitTranscodeJobRequest();
        SubmitTranscodeJobRequest.SubmitTranscodeJobRequestInputGroup inputGroup =
                new SubmitTranscodeJobRequest.SubmitTranscodeJobRequestInputGroup();
        inputGroup.setType("OSS");
        inputGroup.setInputUrl(inputUrl);
        inputGroup.setMedia(inputUrl);

        request.setInputGroup(List.of(inputGroup));

        List<SubmitTranscodeJobRequest.SubmitTranscodeJobRequestOutputGroup> outputGroups = new ArrayList<>();
        List<MpsOutputSpec> specs = job.getOutputs();

        if (specs == null || specs.isEmpty()) {
            specs = List.of(MpsOutputSpec.builder()
                    .quality("default")
                    .templateId(job.getTemplateId())
                    .outputObject(job.getOutputObject())
                    .build());
        }

        for (MpsOutputSpec spec : specs) {
            String specOutputUrl = String.format("oss://%s/%s", job.getOutputBucket(), spec.getOutputObject());

            SubmitTranscodeJobRequest.SubmitTranscodeJobRequestOutputGroupOutput output =
                    new SubmitTranscodeJobRequest.SubmitTranscodeJobRequestOutputGroupOutput();
            output.setType("OSS");
            output.setOutputUrl(specOutputUrl);
            output.setMedia(specOutputUrl);

            SubmitTranscodeJobRequest.SubmitTranscodeJobRequestOutputGroupProcessConfigTranscode transcode =
                    new SubmitTranscodeJobRequest.SubmitTranscodeJobRequestOutputGroupProcessConfigTranscode();
            transcode.setTemplateId(spec.getTemplateId());

            SubmitTranscodeJobRequest.SubmitTranscodeJobRequestOutputGroupProcessConfig processConfig =
                    new SubmitTranscodeJobRequest.SubmitTranscodeJobRequestOutputGroupProcessConfig();
            processConfig.setTranscode(transcode);

            SubmitTranscodeJobRequest.SubmitTranscodeJobRequestOutputGroup outputGroup =
                    new SubmitTranscodeJobRequest.SubmitTranscodeJobRequestOutputGroup();
            outputGroup.setOutput(output);
            outputGroup.setProcessConfig(processConfig);
            outputGroups.add(outputGroup);
        }

        request.setOutputGroup(outputGroups);
        request.setName("xiaohashu-transcode");

        try {
            SubmitTranscodeJobResponse response = client.submitTranscodeJob(request);
            String parentJobId = response.getBody()
                    .getTranscodeParentJob()
                    .getParentJobId();
            log.info("==> IMS 转码任务已提交, parentJobId: {}, input: {}, output: {}",
                    parentJobId, inputUrl, outputUrl);
            return parentJobId;
        } catch (Exception e) {
            throw new IllegalStateException("提交 IMS 转码任务失败", e);
        }
    }

    @Override
    public IceJobInfo queryJob(String parentJobId) {
        GetTranscodeJobRequest request = new GetTranscodeJobRequest();
        request.setParentJobId(parentJobId);

        try {
            GetTranscodeJobResponse response = client.getTranscodeJob(request);
            GetTranscodeJobResponseBodyTranscodeParentJob job =
                    response.getBody().getTranscodeParentJob();

            if (job == null) {
                throw new IllegalStateException("IMS 未返回转码任务: " + parentJobId);
            }

            String outputUrl = null;
            Long duration = null;

            if (job.getTranscodeJobList() != null && !job.getTranscodeJobList().isEmpty()) {
                GetTranscodeJobResponseBodyTranscodeParentJobTranscodeJobList first =
                        job.getTranscodeJobList().get(0);

                if (first.getOutput() != null) {
                    outputUrl = first.getOutput().getOutputUrl();
                }

                if (first.getOutFileMeta() != null && first.getOutFileMeta().getFileBasicInfo() != null) {
                    GetTranscodeJobResponseBodyTranscodeParentJobTranscodeJobListOutFileMetaFileBasicInfo fileBasicInfo =
                            first.getOutFileMeta().getFileBasicInfo();

                    if (StringUtils.isBlank(outputUrl)) {
                        outputUrl = fileBasicInfo.getFileUrl();
                    }
                    duration = parseDuration(fileBasicInfo.getDuration());
                }
            }

            return IceJobInfo.builder()
                    .parentJobId(job.getParentJobId())
                    .status(job.getStatus())
                    .outputUrl(outputUrl)
                    .duration(duration)
                    .build();
        } catch (Exception e) {
            throw new IllegalStateException("查询 IMS 转码任务失败", e);
        }
    }

    private Long parseDuration(String duration) {
        if (StringUtils.isBlank(duration)) {
            return null;
        }

        try {
            return (long) Double.parseDouble(duration);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
