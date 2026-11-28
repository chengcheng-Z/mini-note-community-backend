package com.quanxiaoha.xiaohashu.oss.biz.service.impl;

import com.quanxiaoha.xiaohashu.oss.biz.domain.dataobject.VideoAssetDO;
import com.quanxiaoha.xiaohashu.oss.biz.domain.mapper.VideoAssetDOMapper;
import com.quanxiaoha.xiaohashu.oss.biz.enums.VideoStatusEnum;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.UploadedPart;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.VideoAssetContext;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.VideoPlayRspVO;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.VideoPrepareCmd;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.VideoStatusRspVO;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.VideoUploadTicket;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.VodCallbackReqVO;
import com.quanxiaoha.xiaohashu.oss.biz.service.VideoService;
import com.quanxiaoha.xiaohashu.oss.biz.strategy.video.VideoStorageStrategy;
import com.quanxiaoha.xiaohashu.oss.biz.util.VideoKeyGenerator;
import com.quanxiaoha.xiaohashu.oss.biz.vod.model.VideoStatusSnapshot;
import com.quanxiaoha.xiaohashu.oss.dto.VideoAssetDTO;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

/**
 * @description: 视频服务实现
 **/
@Service
public class VideoServiceImpl implements VideoService {

    private final VideoStorageStrategy videoStorageStrategy;

    private final VideoAssetDOMapper videoAssetDOMapper;

    private final VideoKeyGenerator videoKeyGenerator;

    public VideoServiceImpl(VideoStorageStrategy videoStorageStrategy,
                            VideoAssetDOMapper videoAssetDOMapper,
                            VideoKeyGenerator videoKeyGenerator) {
        this.videoStorageStrategy = videoStorageStrategy;
        this.videoAssetDOMapper = videoAssetDOMapper;
        this.videoKeyGenerator = videoKeyGenerator;
    }

    @Override
    public VideoUploadTicket initUpload(VideoPrepareCmd cmd) {
        String videoKey = videoKeyGenerator.generate(cmd.getUserId());
        cmd.setVideoKey(videoKey);

        VideoUploadTicket ticket = videoStorageStrategy.initUpload(cmd);

        LocalDateTime now = LocalDateTime.now();
        VideoAssetDO asset = VideoAssetDO.builder()
                .videoKey(videoKey)
                .userId(cmd.getUserId())
                .provider(ticket.getProvider())
                .providerVideoId(ticket.getProviderVideoId())
                .objectKey(ticket.getObjectKey())
                .status(VideoStatusEnum.INIT.getCode())
                .size(cmd.getFileSize())
                .createTime(now)
                .updateTime(now)
                .isDeleted(Boolean.FALSE)
                .build();
        videoAssetDOMapper.insertSelective(asset);

        return ticket;
    }

    @Override
    public VideoUploadTicket refreshUpload(String videoKey) {
        VideoAssetDO asset = loadAsset(videoKey);
        return videoStorageStrategy.refreshUpload(toContext(asset), null);
    }

    @Override
    public VideoStatusRspVO completeUpload(String videoKey, String uploadId, List<UploadedPart> parts) {
        VideoAssetDO asset = loadAsset(videoKey);
        VideoAssetContext ctx = toContext(asset);
        VideoStatusEnum status = videoStorageStrategy.completeUpload(ctx, uploadId, parts);

        videoAssetDOMapper.updateByVideoKeySelective(VideoAssetDO.builder()
                .videoKey(videoKey)
                .providerVideoId(ctx.getProviderVideoId())
                .status(status.getCode())
                .updateTime(LocalDateTime.now())
                .build());

        return toStatusVO(asset.getVideoKey(), status, asset.getDuration(), asset.getCoverUrl());
    }

    @Override
    public VideoStatusRspVO getStatus(String videoKey) {
        VideoAssetDO asset = loadAsset(videoKey);
        VideoStatusEnum status = VideoStatusEnum.fromCode(asset.getStatus());

        if (status != VideoStatusEnum.READY && status != VideoStatusEnum.FAILED) {
            VideoStatusSnapshot snapshot = videoStorageStrategy.refreshStatus(toContext(asset));

            if (snapshot != null && snapshot.getStatus() != null) {
                videoAssetDOMapper.updateByVideoKeySelective(VideoAssetDO.builder()
                        .videoKey(videoKey)
                        .status(snapshot.getStatus().getCode())
                        .duration(snapshot.getDuration())
                        .coverUrl(snapshot.getCoverUrl())
                        .updateTime(LocalDateTime.now())
                        .build());

                asset.setStatus(snapshot.getStatus().getCode());

                if (snapshot.getDuration() != null) {
                    asset.setDuration(snapshot.getDuration());
                }

                if (snapshot.getCoverUrl() != null) {
                    asset.setCoverUrl(snapshot.getCoverUrl());
                }

                status = snapshot.getStatus();
            }
        }

        return toStatusVO(asset.getVideoKey(), status, asset.getDuration(), asset.getCoverUrl());
    }

    @Override
    public VideoPlayRspVO getPlayInfo(String videoKey) {
        VideoAssetDO asset = loadAsset(videoKey);
        VideoStatusRspVO status = getStatus(videoKey);

        if (status.getStatus() != VideoStatusEnum.READY) {
            throw new IllegalStateException("视频尚未就绪");
        }

        return videoStorageStrategy.getPlayInfo(toContext(asset));
    }

    @Override
    public void delete(String videoKey) {
        VideoAssetDO asset = loadAsset(videoKey);
        videoStorageStrategy.delete(toContext(asset));

        videoAssetDOMapper.updateByVideoKeySelective(VideoAssetDO.builder()
                .videoKey(videoKey)
                .isDeleted(Boolean.TRUE)
                .updateTime(LocalDateTime.now())
                .build());
    }

    @Override
    public void handleTranscodeCallback(VodCallbackReqVO callback) {
        VideoAssetDO asset = videoAssetDOMapper.selectByProviderVideoId(callback.getVideoId());
        if (asset == null) {
            return;
        }

        boolean success = Boolean.TRUE.equals(callback.getSuccess());
        VideoStatusEnum status = success ? VideoStatusEnum.READY : VideoStatusEnum.FAILED;

        videoAssetDOMapper.updateByVideoKeySelective(VideoAssetDO.builder()
                .videoKey(asset.getVideoKey())
                .status(status.getCode())
                .duration(callback.getDuration())
                .coverUrl(callback.getCoverUrl())
                .errorMsg(success ? null : callback.getErrorMsg())
                .updateTime(LocalDateTime.now())
                .build());
    }

    @Override
    public VideoAssetDTO findAsset(String videoKey) {
        VideoAssetDO asset = videoAssetDOMapper.selectByVideoKey(videoKey);
        return asset == null ? null : toAssetDTO(asset);
    }

    @Override
    public List<VideoAssetDTO> findAssets(List<String> videoKeys) {
        if (videoKeys == null || videoKeys.isEmpty()) {
            return Collections.emptyList();
        }
        return videoAssetDOMapper.selectByVideoKeys(videoKeys).stream()
                .map(this::toAssetDTO)
                .toList();
    }

    private VideoAssetDTO toAssetDTO(VideoAssetDO asset) {
        return VideoAssetDTO.builder()
                .videoKey(asset.getVideoKey())
                .userId(asset.getUserId())
                .status(asset.getStatus())
                .duration(asset.getDuration())
                .coverUrl(asset.getCoverUrl())
                .providerVideoId(asset.getProviderVideoId())
                .build();
    }

    private VideoAssetDO loadAsset(String videoKey) {
        VideoAssetDO asset = videoAssetDOMapper.selectByVideoKey(videoKey);
        if (asset == null) {
            throw new IllegalArgumentException("视频不存在");
        }
        return asset;
    }

    private VideoAssetContext toContext(VideoAssetDO asset) {
        return VideoAssetContext.builder()
                .videoKey(asset.getVideoKey())
                .provider(asset.getProvider())
                .providerVideoId(asset.getProviderVideoId())
                .objectKey(asset.getObjectKey())
                .size(asset.getSize())
                .duration(asset.getDuration())
                .coverUrl(asset.getCoverUrl())
                .build();
    }

    private VideoStatusRspVO toStatusVO(String videoKey, VideoStatusEnum status,
                                        Long duration, String coverUrl) {
        return VideoStatusRspVO.builder()
                .videoKey(videoKey)
                .status(status)
                .duration(duration)
                .coverUrl(coverUrl)
                .build();
    }
}
