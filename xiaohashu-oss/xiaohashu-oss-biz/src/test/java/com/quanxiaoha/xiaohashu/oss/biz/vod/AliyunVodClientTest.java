package com.quanxiaoha.xiaohashu.oss.biz.vod;

import com.aliyuncs.DefaultAcsClient;
import com.aliyuncs.vod.model.v20170321.CreateUploadVideoRequest;
import com.aliyuncs.vod.model.v20170321.CreateUploadVideoResponse;
import com.aliyuncs.vod.model.v20170321.GetPlayInfoResponse;
import com.aliyuncs.vod.model.v20170321.GetPlayInfoRequest;
import com.aliyuncs.vod.model.v20170321.GetVideoInfoResponse;
import com.quanxiaoha.xiaohashu.oss.biz.config.VodProperties;
import com.quanxiaoha.xiaohashu.oss.biz.vod.model.VodPlayInfo;
import com.quanxiaoha.xiaohashu.oss.biz.vod.model.VodUploadCredential;
import com.quanxiaoha.xiaohashu.oss.biz.vod.model.VodVideoInfo;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class AliyunVodClientTest {

    private final DefaultAcsClient acsClient = mock(DefaultAcsClient.class);
    private final VodProperties vodProperties = new VodProperties();
    private final AliyunVodClient vodClient = new AliyunVodClient(acsClient, vodProperties);

    @Test
    void create_upload_video_maps_credential() throws Exception {
        CreateUploadVideoResponse response = new CreateUploadVideoResponse();
        response.setVideoId("vid-1");
        response.setUploadAuth("auth");
        response.setUploadAddress("addr");
        doReturn(response).when(acsClient).getAcsResponse(any());

        VodUploadCredential credential = vodClient.createUploadVideo("t", "a.mp4", 100L);

        assertThat(credential.getVideoId()).isEqualTo("vid-1");
        assertThat(credential.getUploadAuth()).isEqualTo("auth");
        assertThat(credential.getUploadAddress()).isEqualTo("addr");

        ArgumentCaptor<CreateUploadVideoRequest> captor = ArgumentCaptor.forClass(CreateUploadVideoRequest.class);
        verify(acsClient).getAcsResponse(captor.capture());
        assertThat(captor.getValue().getFileName()).isEqualTo("a.mp4");
        assertThat(captor.getValue().getFileSize()).isEqualTo(100L);
    }

    @Test
    void get_video_info_maps_duration_and_cover() throws Exception {
        GetVideoInfoResponse.Video video = new GetVideoInfoResponse.Video();
        video.setVideoId("vid-1");
        video.setStatus("Normal");
        video.setDuration(12.8F);
        video.setCoverURL("https://cover");
        GetVideoInfoResponse response = new GetVideoInfoResponse();
        response.setVideo(video);
        doReturn(response).when(acsClient).getAcsResponse(any());

        VodVideoInfo info = vodClient.getVideoInfo("vid-1");

        assertThat(info.getStatus()).isEqualTo("Normal");
        assertThat(info.getDuration()).isEqualTo(12L);
        assertThat(info.getCoverUrl()).isEqualTo("https://cover");
    }

    @Test
    void get_play_info_returns_first_play_url() throws Exception {
        GetPlayInfoResponse.PlayInfo playInfo = new GetPlayInfoResponse.PlayInfo();
        playInfo.setPlayURL("https://cdn/a.m3u8");
        GetPlayInfoResponse response = new GetPlayInfoResponse();
        response.setPlayInfoList(List.of(playInfo));
        doReturn(response).when(acsClient).getAcsResponse(any());

        VodPlayInfo info = vodClient.getPlayInfo("vid-1");

        assertThat(info.getPlayUrl()).isEqualTo("https://cdn/a.m3u8");

        ArgumentCaptor<GetPlayInfoRequest> captor = ArgumentCaptor.forClass(GetPlayInfoRequest.class);
        verify(acsClient).getAcsResponse(captor.capture());
        assertThat(captor.getValue().getAuthTimeout()).isEqualTo(3600L);
    }
}
