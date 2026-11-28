package com.quanxiaoha.xiaohashu.oss.biz.strategy.video.impl;

import com.quanxiaoha.xiaohashu.oss.biz.config.VodProperties;
import com.quanxiaoha.xiaohashu.oss.biz.enums.VideoStatusEnum;
import com.quanxiaoha.xiaohashu.oss.biz.enums.VideoUploadMode;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.VideoAssetContext;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.VideoPlayRspVO;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.VideoPrepareCmd;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.VideoUploadTicket;
import com.quanxiaoha.xiaohashu.oss.biz.vod.VodClient;
import com.quanxiaoha.xiaohashu.oss.biz.vod.model.VodPlayInfo;
import com.quanxiaoha.xiaohashu.oss.biz.vod.model.VodUploadCredential;
import org.junit.jupiter.api.Test;

import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AliyunVodVideoStorageStrategyTest {

    private final VodClient vodClient = mock(VodClient.class);
    private final VodProperties vodProperties = new VodProperties();

    private final AliyunVodVideoStorageStrategy strategy =
            new AliyunVodVideoStorageStrategy(vodClient, vodProperties);

    @Test
    void init_upload_returns_vod_ticket() {
        when(vodClient.createUploadVideo("a.mp4", "a.mp4", 100L))
                .thenReturn(VodUploadCredential.builder()
                        .videoId("vid-1")
                        .uploadAuth("auth")
                        .uploadAddress("addr")
                        .build());

        VideoPrepareCmd cmd = VideoPrepareCmd.builder()
                .videoKey("v_1")
                .fileName("a.mp4")
                .fileSize(100L)
                .build();
        VideoUploadTicket ticket = strategy.initUpload(cmd);

        assertThat(ticket.getProvider()).isEqualTo("aliyun_vod");
        assertThat(ticket.getProviderVideoId()).isEqualTo("vid-1");
        assertThat(ticket.getUploadMode()).isEqualTo(VideoUploadMode.VOD_AUTH);
        assertThat(ticket.getUploadAuth()).isEqualTo("auth");
        assertThat(ticket.getUploadAddress()).isEqualTo("addr");
        assertThat(ticket.getVideoKey()).isEqualTo("v_1");
    }

    @Test
    void complete_upload_submits_transcode() {
        vodProperties.setTemplateGroupId("tg-1");
        VideoAssetContext ctx = VideoAssetContext.builder()
                .videoKey("v_1")
                .providerVideoId("vid-1")
                .build();

        VideoStatusEnum status = strategy.completeUpload(ctx, null, Collections.emptyList());

        assertThat(status).isEqualTo(VideoStatusEnum.TRANSCODING);
        verify(vodClient).submitTranscode("vid-1", "tg-1");
    }

    @Test
    void get_play_info_maps_play_url() {
        when(vodClient.getPlayInfo("vid-1"))
                .thenReturn(VodPlayInfo.builder().playUrl("https://cdn/a.m3u8").build());
        VideoAssetContext ctx = VideoAssetContext.builder()
                .videoKey("v_1")
                .providerVideoId("vid-1")
                .build();

        VideoPlayRspVO rsp = strategy.getPlayInfo(ctx);

        assertThat(rsp.getVideoKey()).isEqualTo("v_1");
        assertThat(rsp.getPlayUrl()).isEqualTo("https://cdn/a.m3u8");
    }
}
