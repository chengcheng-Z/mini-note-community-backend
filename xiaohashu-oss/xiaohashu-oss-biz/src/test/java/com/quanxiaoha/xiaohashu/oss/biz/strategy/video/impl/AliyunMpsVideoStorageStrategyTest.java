package com.quanxiaoha.xiaohashu.oss.biz.strategy.video.impl;

import com.aliyun.oss.OSS;
import com.aliyun.oss.model.InitiateMultipartUploadResult;
import com.aliyun.oss.model.PartListing;
import com.aliyun.oss.model.PartSummary;
import com.quanxiaoha.xiaohashu.oss.biz.config.MpsProperties;
import com.quanxiaoha.xiaohashu.oss.biz.enums.VideoStatusEnum;
import com.quanxiaoha.xiaohashu.oss.biz.enums.VideoUploadMode;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.VideoAssetContext;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.VideoPlayRspVO;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.VideoPrepareCmd;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.VideoUploadTicket;
import com.quanxiaoha.xiaohashu.oss.biz.ice.IceClient;
import com.quanxiaoha.xiaohashu.oss.biz.ice.IceJobInfo;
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

    private final IceClient iceClient = mock(IceClient.class);
    private final OSS ossClient = mock(OSS.class);

    private MpsProperties properties() {
        MpsProperties properties = new MpsProperties();
        properties.setPipelineId("pipeline-1");
        properties.setTemplateId("template-1");
        properties.setTemplates("720P:template-1");
        properties.setBucket("mumubucket260303");
        properties.setOssEndpoint("oss-cn-beijing.aliyuncs.com");
        properties.setOutputLocation("oss-cn-beijing");
        properties.setOutputPrefix("transcoded/");
        properties.setOutputSuffix(".mp4");
        properties.setPlayBaseUrl("https://cdn.example.com/");
        return properties;
    }

    @Test
    void init_upload_returns_multipart_ticket() throws Exception {
        InitiateMultipartUploadResult initiate = new InitiateMultipartUploadResult();
        initiate.setUploadId("upload-1");
        when(ossClient.initiateMultipartUpload(any())).thenReturn(initiate);
        when(ossClient.generatePresignedUrl(any())).thenReturn(new URL("http://oss/part"));

        AliyunMpsVideoStorageStrategy strategy = new AliyunMpsVideoStorageStrategy(
                iceClient, properties(), ossClient);

        VideoUploadTicket ticket = strategy.initUpload(VideoPrepareCmd.builder()
                .videoKey("v_1_abc")
                .userId(1L)
                .fileName("a.mp4")
                .fileSize(12L * 1024 * 1024)
                .build());

        assertThat(ticket.getUploadMode()).isEqualTo(VideoUploadMode.OSS_MULTIPART);
        assertThat(ticket.getUploadId()).isEqualTo("upload-1");
        assertThat(ticket.getObjectKey()).isEqualTo("video/1/v_1_abc.mp4");
        assertThat(ticket.getPartSize()).isEqualTo(10L * 1024 * 1024);
        assertThat(ticket.getParts()).hasSize(2);
    }

    @Test
    void refresh_upload_returns_new_part_urls() throws Exception {
        when(ossClient.generatePresignedUrl(any())).thenReturn(new URL("http://oss/part"));

        AliyunMpsVideoStorageStrategy strategy = new AliyunMpsVideoStorageStrategy(
                iceClient, properties(), ossClient);

        VideoUploadTicket ticket = strategy.refreshUpload(VideoAssetContext.builder()
                .videoKey("v_1_abc")
                .objectKey("video/1/v_1_abc.mp4")
                .providerVideoId("upload-1")
                .size(12L * 1024 * 1024)
                .build(), null);

        assertThat(ticket.getUploadId()).isEqualTo("upload-1");
        assertThat(ticket.getParts()).hasSize(2);
    }

    @Test
    void complete_completes_multipart_and_submits_mps_job() {
        PartListing listing = new PartListing();
        PartSummary part = new PartSummary();
        part.setPartNumber(1);
        part.setETag("etag-1");
        listing.setParts(List.of(part));
        when(ossClient.listParts(any())).thenReturn(listing);
        when(iceClient.submitTranscodeJob(any())).thenReturn("job-1");

        AliyunMpsVideoStorageStrategy strategy = new AliyunMpsVideoStorageStrategy(
                iceClient, properties(), ossClient);

        VideoAssetContext ctx = VideoAssetContext.builder()
                .videoKey("v_1_abc")
                .objectKey("video/1/v_1_abc.mp4")
                .providerVideoId("upload-1")
                .build();

        VideoStatusEnum status = strategy.completeUpload(ctx, null, List.of());

        assertThat(status).isEqualTo(VideoStatusEnum.TRANSCODING);
        assertThat(ctx.getProviderVideoId()).isEqualTo("job-1");

        ArgumentCaptor<MpsTranscodeJob> captor = ArgumentCaptor.forClass(MpsTranscodeJob.class);
        verify(iceClient).submitTranscodeJob(captor.capture());
        assertThat(captor.getValue().getOutputObject()).isEqualTo("transcoded/v_1_abc.mp4");
    }

    @Test
    void refresh_status_maps_transcode_success_to_ready() {
        when(iceClient.queryJob("job-1")).thenReturn(IceJobInfo.builder()
                .parentJobId("job-1")
                .status("Success")
                .duration(12L)
                .build());
        AliyunMpsVideoStorageStrategy strategy = new AliyunMpsVideoStorageStrategy(
                iceClient, properties(), ossClient);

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
                iceClient, properties(), ossClient);

        VideoPlayRspVO playInfo = strategy.getPlayInfo(VideoAssetContext.builder()
                .videoKey("v_1_abc")
                .build());

        assertThat(playInfo.getPlayUrl()).isEqualTo("https://cdn.example.com/transcoded/v_1_abc.mp4");
    }
}
