package com.quanxiaoha.xiaohashu.oss.biz.mps;

import com.aliyuncs.DefaultAcsClient;
import com.aliyuncs.exceptions.ClientException;
import com.aliyuncs.mts.model.v20140618.QueryJobListRequest;
import com.aliyuncs.mts.model.v20140618.QueryJobListResponse;
import com.aliyuncs.mts.model.v20140618.SubmitJobsRequest;
import com.aliyuncs.mts.model.v20140618.SubmitJobsResponse;
import com.quanxiaoha.framework.common.util.JsonUtils;
import com.quanxiaoha.xiaohashu.oss.biz.mps.model.MpsJobInfo;
import com.quanxiaoha.xiaohashu.oss.biz.mps.model.MpsTranscodeJob;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Map;

/**
 * @description: 阿里云 MPS 客户端
 **/
@Slf4j
public class AliyunMpsClient implements MpsClient {

    private final DefaultAcsClient acsClient;

    public AliyunMpsClient(DefaultAcsClient acsClient) {
        this.acsClient = acsClient;
    }

    @Override
    public String submitTranscodeJob(MpsTranscodeJob job) {
        SubmitJobsRequest request = new SubmitJobsRequest();
        request.setInput(JsonUtils.toJsonString(Map.of(
                "Bucket", job.getInputBucket(),
                "Location", job.getInputLocation(),
                "Object", job.getInputObject()
        )));
        request.setOutputBucket(job.getOutputBucket());
        request.setOutputLocation(job.getOutputLocation());
        request.setPipelineId(job.getPipelineId());
        request.setOutputs(JsonUtils.toJsonString(List.of(Map.of(
                "OutputObject", job.getOutputObject(),
                "TemplateId", job.getTemplateId()
        ))));

        try {
            SubmitJobsResponse response = acsClient.getAcsResponse(request);
            List<SubmitJobsResponse.JobResult> results = response.getJobResultList();

            if (results == null || results.isEmpty() || results.get(0).getJob() == null) {
                throw new IllegalStateException("MPS 未返回转码任务 ID");
            }

            String jobId = results.get(0).getJob().getJobId();
            log.info("==> MPS 转码任务已提交, jobId: {}", jobId);
            return jobId;
        } catch (ClientException e) {
            throw new IllegalStateException("提交 MPS 转码任务失败", e);
        }
    }

    @Override
    public MpsJobInfo queryJob(String jobId) {
        QueryJobListRequest request = new QueryJobListRequest();
        request.setJobIds(jobId);

        try {
            QueryJobListResponse response = acsClient.getAcsResponse(request);
            List<QueryJobListResponse.Job> jobs = response.getJobList();

            if (jobs == null || jobs.isEmpty()) {
                throw new IllegalStateException("MPS 未找到任务: " + jobId);
            }

            QueryJobListResponse.Job job = jobs.get(0);
            return MpsJobInfo.builder()
                    .jobId(job.getJobId())
                    .state(job.getState())
                    .build();
        } catch (ClientException e) {
            throw new IllegalStateException("查询 MPS 任务失败", e);
        }
    }
}
