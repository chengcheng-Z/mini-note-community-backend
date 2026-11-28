package com.quanxiaoha.xiaohashu.oss.biz.controller;

import com.quanxiaoha.framework.biz.context.holder.LoginUserContextHolder;
import com.quanxiaoha.framework.common.response.Response;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.VideoKeyReqVO;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.VideoPlayRspVO;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.VideoPrepareCmd;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.VideoStatusRspVO;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.VideoUploadCompleteReqVO;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.VideoUploadInitReqVO;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.VideoUploadTicket;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.VodCallbackReqVO;
import com.quanxiaoha.xiaohashu.oss.biz.service.VideoService;
import com.quanxiaoha.xiaohashu.oss.dto.VideoAssetDTO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Objects;

/**
 * @description: 视频上传/播放接口
 **/
@RestController
@RequestMapping("/file/video")
public class VideoController {

    private final VideoService videoService;

    public VideoController(VideoService videoService) {
        this.videoService = videoService;
    }

    @PostMapping("/upload/init")
    public Response<VideoUploadTicket> initUpload(@RequestBody VideoUploadInitReqVO req) {
        Long userId = requireLogin();
        VideoPrepareCmd cmd = VideoPrepareCmd.builder()
                .userId(userId)
                .fileName(req.getFileName())
                .fileSize(req.getFileSize())
                .contentType(req.getContentType())
                .fileHash(req.getFileHash())
                .build();
        return Response.success(videoService.initUpload(cmd));
    }

    @PostMapping("/upload/refresh")
    public Response<VideoUploadTicket> refreshUpload(@RequestBody VideoKeyReqVO req) {
        requireLogin();
        return Response.success(videoService.refreshUpload(req.getVideoKey()));
    }

    @PostMapping("/upload/complete")
    public Response<VideoStatusRspVO> completeUpload(@RequestBody VideoUploadCompleteReqVO req) {
        requireLogin();
        return Response.success(videoService.completeUpload(
                req.getVideoKey(), req.getUploadId(), req.getParts()));
    }

    @GetMapping("/status")
    public Response<VideoStatusRspVO> getStatus(@RequestParam("videoKey") String videoKey) {
        return Response.success(videoService.getStatus(videoKey));
    }

    @PostMapping("/play")
    public Response<VideoPlayRspVO> getPlayInfo(@RequestBody VideoKeyReqVO req) {
        return Response.success(videoService.getPlayInfo(req.getVideoKey()));
    }

    @PostMapping("/callback")
    public Response<?> callback(@RequestBody VodCallbackReqVO req) {
        videoService.handleTranscodeCallback(req);
        return Response.success();
    }

    @PostMapping("/asset")
    public Response<VideoAssetDTO> findAsset(@RequestParam("videoKey") String videoKey) {
        return Response.success(videoService.findAsset(videoKey));
    }

    @PostMapping("/assets")
    public Response<java.util.List<VideoAssetDTO>> findAssets(@RequestBody java.util.List<String> videoKeys) {
        return Response.success(videoService.findAssets(videoKeys));
    }

    private Long requireLogin() {
        Long userId = LoginUserContextHolder.getUserId();
        if (Objects.isNull(userId)) {
            throw new IllegalArgumentException("请先登录");
        }
        return userId;
    }
}
