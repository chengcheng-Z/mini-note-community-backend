package com.quanxiaoha.xiaohashu.oss.biz.service.impl;

import com.quanxiaoha.xiaohashu.oss.biz.domain.dataobject.VideoAssetDO;
import com.quanxiaoha.xiaohashu.oss.biz.domain.mapper.VideoAssetDOMapper;
import com.quanxiaoha.xiaohashu.oss.biz.enums.VideoStatusEnum;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.VideoPlayRspVO;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.VideoPrepareCmd;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.VideoStatusRspVO;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.VideoUploadTicket;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.VodCallbackReqVO;
import com.quanxiaoha.xiaohashu.oss.biz.strategy.video.VideoStorageStrategy;
import com.quanxiaoha.xiaohashu.oss.biz.util.VideoKeyGenerator;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class VideoServiceImplTest {

    private final VideoStorageStrategy strategy = mock(VideoStorageStrategy.class);
    private final VideoAssetDOMapper mapper = mock(VideoAssetDOMapper.class);
    private final VideoKeyGenerator keyGenerator = mock(VideoKeyGenerator.class);

    private final VideoServiceImpl service = new VideoServiceImpl(strategy, mapper, keyGenerator);

    @Test
    void init_upload_generates_key_and_returns_ticket() {
        VideoPrepareCmd cmd = VideoPrepareCmd.builder()
                .userId(9L)
                .fileName("a.mp4")
                .fileSize(1024L)
                .build();
        when(keyGenerator.generate(9L)).thenReturn("v_test");

        VideoUploadTicket ticket = VideoUploadTicket.builder()
                .videoKey("v_test")
                .provider("aliyun_vod")
                .providerVideoId("vid-1")
                .build();
        when(strategy.initUpload(any())).thenReturn(ticket);

        VideoUploadTicket result = service.initUpload(cmd);

        assertThat(result).isSameAs(ticket);

        ArgumentCaptor<VideoPrepareCmd> cmdCaptor = ArgumentCaptor.forClass(VideoPrepareCmd.class);
        verify(strategy).initUpload(cmdCaptor.capture());
        assertThat(cmdCaptor.getValue().getVideoKey()).isEqualTo("v_test");
    }

    @Test
    void init_upload_persists_asset() {
        VideoPrepareCmd cmd = VideoPrepareCmd.builder()
                .userId(9L)
                .fileName("a.mp4")
                .fileSize(2048L)
                .build();
        when(keyGenerator.generate(9L)).thenReturn("v_test");
        when(strategy.initUpload(any())).thenReturn(VideoUploadTicket.builder()
                .videoKey("v_test")
                .provider("aliyun_vod")
                .providerVideoId("vid-1")
                .build());

        service.initUpload(cmd);

        ArgumentCaptor<VideoAssetDO> captor = ArgumentCaptor.forClass(VideoAssetDO.class);
        verify(mapper).insertSelective(captor.capture());
        VideoAssetDO saved = captor.getValue();
        assertThat(saved.getVideoKey()).isEqualTo("v_test");
        assertThat(saved.getUserId()).isEqualTo(9L);
        assertThat(saved.getProvider()).isEqualTo("aliyun_vod");
        assertThat(saved.getProviderVideoId()).isEqualTo("vid-1");
        assertThat(saved.getStatus()).isEqualTo(VideoStatusEnum.INIT.getCode());
        assertThat(saved.getSize()).isEqualTo(2048L);
    }

    @Test
    void complete_upload_updates_status() {
        VideoAssetDO asset = VideoAssetDO.builder()
                .videoKey("v_1")
                .providerVideoId("vid-1")
                .status(VideoStatusEnum.UPLOADED.getCode())
                .build();
        when(mapper.selectByVideoKey("v_1")).thenReturn(asset);
        when(strategy.completeUpload(any(), eq("up-1"), any()))
                .thenReturn(VideoStatusEnum.TRANSCODING);

        VideoStatusRspVO rsp = service.completeUpload("v_1", "up-1", Collections.emptyList());

        assertThat(rsp.getStatus()).isEqualTo(VideoStatusEnum.TRANSCODING);
        ArgumentCaptor<VideoAssetDO> captor = ArgumentCaptor.forClass(VideoAssetDO.class);
        verify(mapper).updateByVideoKeySelective(captor.capture());
        assertThat(captor.getValue().getStatus()).isEqualTo(VideoStatusEnum.TRANSCODING.getCode());
    }

    @Test
    void get_status_returns_asset_status() {
        when(mapper.selectByVideoKey("v_1")).thenReturn(VideoAssetDO.builder()
                .videoKey("v_1")
                .status(VideoStatusEnum.READY.getCode())
                .duration(12L)
                .coverUrl("https://cover")
                .build());

        VideoStatusRspVO rsp = service.getStatus("v_1");

        assertThat(rsp.getStatus()).isEqualTo(VideoStatusEnum.READY);
        assertThat(rsp.getDuration()).isEqualTo(12L);
        assertThat(rsp.getCoverUrl()).isEqualTo("https://cover");
    }

    @Test
    void get_play_info_rejects_not_ready() {
        when(mapper.selectByVideoKey("v_1")).thenReturn(VideoAssetDO.builder()
                .videoKey("v_1")
                .status(VideoStatusEnum.TRANSCODING.getCode())
                .build());

        assertThatThrownBy(() -> service.getPlayInfo("v_1"))
                .isInstanceOf(IllegalStateException.class);
        verify(strategy, never()).getPlayInfo(any());
    }

    @Test
    void get_play_info_delegates_when_ready() {
        when(mapper.selectByVideoKey("v_1")).thenReturn(VideoAssetDO.builder()
                .videoKey("v_1")
                .providerVideoId("vid-1")
                .status(VideoStatusEnum.READY.getCode())
                .build());
        when(strategy.getPlayInfo(any())).thenReturn(VideoPlayRspVO.builder()
                .videoKey("v_1")
                .playUrl("https://cdn/a.m3u8")
                .build());

        VideoPlayRspVO rsp = service.getPlayInfo("v_1");

        assertThat(rsp.getPlayUrl()).isEqualTo("https://cdn/a.m3u8");
    }

    @Test
    void rejects_unknown_video() {
        when(mapper.selectByVideoKey("missing")).thenReturn(null);

        assertThatThrownBy(() -> service.getStatus("missing"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void transcode_callback_marks_ready_and_backfills() {
        when(mapper.selectByProviderVideoId("vid-1")).thenReturn(VideoAssetDO.builder()
                .videoKey("v_1")
                .status(VideoStatusEnum.TRANSCODING.getCode())
                .build());

        service.handleTranscodeCallback(VodCallbackReqVO.builder()
                .videoId("vid-1")
                .success(Boolean.TRUE)
                .duration(12L)
                .coverUrl("https://cover")
                .build());

        ArgumentCaptor<VideoAssetDO> captor = ArgumentCaptor.forClass(VideoAssetDO.class);
        verify(mapper).updateByVideoKeySelective(captor.capture());
        VideoAssetDO updated = captor.getValue();
        assertThat(updated.getVideoKey()).isEqualTo("v_1");
        assertThat(updated.getStatus()).isEqualTo(VideoStatusEnum.READY.getCode());
        assertThat(updated.getDuration()).isEqualTo(12L);
        assertThat(updated.getCoverUrl()).isEqualTo("https://cover");
    }

    @Test
    void transcode_callback_marks_failed_when_not_success() {
        when(mapper.selectByProviderVideoId("vid-1")).thenReturn(VideoAssetDO.builder()
                .videoKey("v_1")
                .status(VideoStatusEnum.TRANSCODING.getCode())
                .build());

        service.handleTranscodeCallback(VodCallbackReqVO.builder()
                .videoId("vid-1")
                .success(Boolean.FALSE)
                .errorMsg("transcode error")
                .build());

        ArgumentCaptor<VideoAssetDO> captor = ArgumentCaptor.forClass(VideoAssetDO.class);
        verify(mapper).updateByVideoKeySelective(captor.capture());
        assertThat(captor.getValue().getStatus()).isEqualTo(VideoStatusEnum.FAILED.getCode());
        assertThat(captor.getValue().getErrorMsg()).isEqualTo("transcode error");
    }

    @Test
    void transcode_callback_ignores_unknown_video() {
        when(mapper.selectByProviderVideoId("unknown")).thenReturn(null);

        service.handleTranscodeCallback(VodCallbackReqVO.builder()
                .videoId("unknown")
                .success(Boolean.TRUE)
                .build());

        verify(mapper, never()).updateByVideoKeySelective(any());
    }
}
