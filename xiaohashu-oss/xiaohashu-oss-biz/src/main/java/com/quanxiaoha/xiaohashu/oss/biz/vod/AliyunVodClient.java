package com.quanxiaoha.xiaohashu.oss.biz.vod;

import com.aliyuncs.DefaultAcsClient;
import com.aliyuncs.exceptions.ClientException;
import com.aliyuncs.vod.model.v20170321.CreateUploadVideoRequest;
import com.aliyuncs.vod.model.v20170321.CreateUploadVideoResponse;
import com.aliyuncs.vod.model.v20170321.GetPlayInfoRequest;
import com.aliyuncs.vod.model.v20170321.GetPlayInfoResponse;
import com.aliyuncs.vod.model.v20170321.GetVideoInfoRequest;
import com.aliyuncs.vod.model.v20170321.GetVideoInfoResponse;
import com.aliyuncs.vod.model.v20170321.RefreshUploadVideoRequest;
import com.aliyuncs.vod.model.v20170321.RefreshUploadVideoResponse;
import com.aliyuncs.vod.model.v20170321.SubmitTranscodeJobsRequest;
import com.quanxiaoha.xiaohashu.oss.biz.config.VodProperties;
import com.quanxiaoha.xiaohashu.oss.biz.vod.model.VodPlayInfo;
import com.quanxiaoha.xiaohashu.oss.biz.vod.model.VodUploadCredential;
import com.quanxiaoha.xiaohashu.oss.biz.vod.model.VodVideoInfo;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * @description: 阿里云 VOD 客户端实现
 **/
@Component
public class AliyunVodClient implements VodClient {

    private final DefaultAcsClient acsClient;

    private final VodProperties vodProperties;

    public AliyunVodClient(DefaultAcsClient acsClient, VodProperties vodProperties) {
        this.acsClient = acsClient;
        this.vodProperties = vodProperties;
    }

    @Override
    public VodUploadCredential createUploadVideo(String title, String fileName, long fileSize) {
        CreateUploadVideoRequest request = new CreateUploadVideoRequest();
        request.setTitle(title);
        request.setFileName(fileName);
        request.setFileSize(fileSize);
        try {
            CreateUploadVideoResponse response = acsClient.getAcsResponse(request);
            return VodUploadCredential.builder()
                    .videoId(response.getVideoId())
                    .uploadAuth(response.getUploadAuth())
                    .uploadAddress(response.getUploadAddress())
                    .build();
        } catch (ClientException e) {
            throw new IllegalStateException("创建 VOD 上传凭证失败", e);
        }
    }

    @Override
    public VodUploadCredential refreshUploadVideo(String videoId) {
        RefreshUploadVideoRequest request = new RefreshUploadVideoRequest();
        request.setVideoId(videoId);
        try {
            RefreshUploadVideoResponse response = acsClient.getAcsResponse(request);
            return VodUploadCredential.builder()
                    .videoId(response.getVideoId())
                    .uploadAuth(response.getUploadAuth())
                    .uploadAddress(response.getUploadAddress())
                    .build();
        } catch (ClientException e) {
            throw new IllegalStateException("刷新 VOD 上传凭证失败", e);
        }
    }

    @Override
    public VodVideoInfo getVideoInfo(String videoId) {
        GetVideoInfoRequest request = new GetVideoInfoRequest();
        request.setVideoId(videoId);
        try {
            GetVideoInfoResponse response = acsClient.getAcsResponse(request);
            GetVideoInfoResponse.Video video = response.getVideo();
            if (video == null) {
                return VodVideoInfo.builder().videoId(videoId).build();
            }
            Float duration = video.getDuration();
            return VodVideoInfo.builder()
                    .videoId(video.getVideoId())
                    .status(video.getStatus())
                    .duration(duration == null ? null : duration.longValue())
                    .coverUrl(video.getCoverURL())
                    .build();
        } catch (ClientException e) {
            throw new IllegalStateException("查询 VOD 视频信息失败", e);
        }
    }

    @Override
    public VodPlayInfo getPlayInfo(String videoId) {
        GetPlayInfoRequest request = new GetPlayInfoRequest();
        request.setVideoId(videoId);
        // 开启 VOD 内置 URL 鉴权，播放地址带时效签名
        request.setAuthTimeout(vodProperties.getUrlAuthExpireSeconds());
        try {
            GetPlayInfoResponse response = acsClient.getAcsResponse(request);
            String playUrl = null;
            List<GetPlayInfoResponse.PlayInfo> playInfos = response.getPlayInfoList();
            if (playInfos != null && !playInfos.isEmpty()) {
                playUrl = playInfos.get(0).getPlayURL();
            }
            return VodPlayInfo.builder().playUrl(playUrl).build();
        } catch (ClientException e) {
            throw new IllegalStateException("获取 VOD 播放信息失败", e);
        }
    }

    @Override
    public void submitTranscode(String videoId, String templateGroupId) {
        SubmitTranscodeJobsRequest request = new SubmitTranscodeJobsRequest();
        request.setVideoId(videoId);
        request.setTemplateGroupId(templateGroupId);
        try {
            acsClient.getAcsResponse(request);
        } catch (ClientException e) {
            throw new IllegalStateException("提交 VOD 转码任务失败", e);
        }
    }
}
