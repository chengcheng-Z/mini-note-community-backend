package com.quanxiaoha.xiaohashu.oss.biz.strategy.video.impl;

import com.aliyun.oss.OSS;
import com.quanxiaoha.xiaohashu.oss.biz.config.MpsProperties;
import com.quanxiaoha.xiaohashu.oss.biz.enums.VideoStatusEnum;
import com.quanxiaoha.xiaohashu.oss.biz.enums.VideoUploadMode;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.VideoAssetContext;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.VideoPlayRspVO;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.VideoPrepareCmd;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.VideoUploadTicket;
import com.quanxiaoha.xiaohashu.oss.biz.mps.MpsClient;
import com.quanxiaoha.xiaohashu.oss.biz.mps.model.MpsJobInfo;
import com.quanxiaoha.xiaohashu.oss.biz.mps.model.MpsTranscodeJob;
import com.quanxiaoha.xiaohashu.oss.biz.vod.model.VideoStatusSnapshot;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.net.URL;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AliyunMpsVideoStorageStrategyTest {

    private final MpsClient mpsClient = mock(MpsClient.class);
    private final OSS ossClient = mock(OSS.class);

    private MpsProperties properties() {
        MpsProperties properties = new MpsProperties();
        properties.setPipelineId("pipeline-1");
        properties.setTemplateId("template-1");
        properties.setBucket("mumubucket260303");
        properties.setOssEndpoint("oss-cn-beijing.aliyuncs.com");
        properties.setOutputLocation("oss-cn-beijing");
        properties.setOutputPrefix("transcoded/");
        properties.setOutputSuffix(".mp4");
        properties.setPlayBaseUrl("https://cdn.example.com/");
        return properties;
    }

    @Test
    void init_upload_returns_oss_presigned_put() throws Exception {
        when(ossClient.generatePresignedUrl(any())).thenReturn(new URL("http://oss/put"));
        AliyunMpsVideoStorageStrategy strategy = new AliyunMpsVideoStorageStrategy(
                mpsClient, properties(), ossClient);

        VideoUploadTicket ticket = strategy.initUpload(VideoPrepareCmd.builder()
                .videoKey("v_1_abc")
                .userId(1L)
                .fileName("a.mp4")
                .fileSize(100L)
                .build());

        assertThat(ticket.getUploadMode()).isEqualTo(VideoUploadMode.PRESIGNED_PUT);
        assertThat(ticket.getObjectKey()).isEqualTo("video/1/v_1_abc.mp4");
        assertThat(ticket.getParts().get(0).getUrl()).isEqualTo("http://oss/put");
    }

    @Test
    void complete_submits_mps_job_and_stores_job_id() {
        when(mpsClient.submitTranscodeJob(any())).thenReturn("job-1");
        AliyunMpsVideoStorageStrategy strategy = new AliyunMpsVideoStorageStrategy(
                mpsClient, properties(), ossClient);

        VideoAssetContext ctx = VideoAssetContext.builder()
                .videoKey("v_1_abc")
                .objectKey("video/1/v_1_abc.mp4")
                .providerVideoId("video/1/v_1_abc.mp4")
                .build();

        VideoStatusEnum status = strategy.completeUpload(ctx, null, List.of());

        assertThat(status).isEqualTo(VideoStatusEnum.TRANSCODING);
        assertThat(ctx.getProviderVideoId()).isEqualTo("job-1");

        ArgumentCaptor<MpsTranscodeJob> captor = ArgumentCaptor.forClass(MpsTranscodeJob.class);
        verify(mpsClient).submitTranscodeJob(captor.capture());
        assertThat(captor.getValue().getOutputObject()).isEqualTo("transcoded/v_1_abc.mp4");
    }

    @Test
    void refresh_status_maps_transcode_success_to_ready() {
        when(mpsClient.queryJob("job-1")).thenReturn(MpsJobInfo.builder()
                .jobId("job-1")
                .state("TranscodeSuccess")
                .duration(12L)
                .build());
        AliyunMpsVideoStorageStrategy strategy = new AliyunMpsVideoStorageStrategy(
                mpsClient, properties(), ossClient);

        VideoStatusSnapshot snapshot = strategy.refreshStatus(VideoAssetContext.builder()
                .videoKey("v_1_abc")
                .providerVideoId("job-1")
                .build());

        assertThat(snapshot.getStatus()).isEqualTo(VideoStatusEnum.READY);
        assertThat(snapshot.getDuration()).isEqualTo(12L);
    }

    @Test
    void play_info_uses_cdn_base_url() {
        AliyunMpsVideoStorageStrategy strategy = new AliyunMpsVideoStorageStrategy(
                mpsClient, properties(), ossClient);

        VideoPlayRspVO playInfo = strategy.getPlayInfo(VideoAssetContext.builder()
                .videoKey("v_1_abc")
                .build());

        assertThat(playInfo.getPlayUrl()).isEqualTo("https://cdn.example.com/transcoded/v_1_abc.mp4");
    }
}
