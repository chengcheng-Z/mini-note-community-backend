package com.quanxiaoha.xiaohashu.oss.biz.strategy.video;

import com.quanxiaoha.xiaohashu.oss.biz.enums.VideoStatusEnum;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.UploadedPart;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.VideoAssetContext;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.VideoPlayRspVO;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.VideoPrepareCmd;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.VideoUploadTicket;
import com.quanxiaoha.xiaohashu.oss.biz.vod.model.VideoStatusSnapshot;

import java.util.List;

/**
 * @description: 视频存储/转码策略，隔离 MinIO 与阿里云 VOD 差异
 **/
public interface VideoStorageStrategy {

    /**
     * 初始化上传
     */
    VideoUploadTicket initUpload(VideoPrepareCmd cmd);

    /**
     * 续签上传凭证（断点续传）
     */
    VideoUploadTicket refreshUpload(VideoAssetContext ctx, String uploadId);

    /**
     * 完成上传
     */
    VideoStatusEnum completeUpload(VideoAssetContext ctx, String uploadId, List<UploadedPart> parts);

    /**
     * 从云侧刷新转码状态。MinIO 本地存储不需要，默认返回 null。
     */
    default VideoStatusSnapshot refreshStatus(VideoAssetContext ctx) {
        return null;
    }

    /**
     * 获取播放信息
     */
    VideoPlayRspVO getPlayInfo(VideoAssetContext ctx);

    /**
     * 删除媒资
     */
    void delete(VideoAssetContext ctx);
}
