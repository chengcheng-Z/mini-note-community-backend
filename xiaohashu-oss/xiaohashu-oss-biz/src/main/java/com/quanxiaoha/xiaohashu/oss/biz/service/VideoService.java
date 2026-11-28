package com.quanxiaoha.xiaohashu.oss.biz.service;

import com.quanxiaoha.xiaohashu.oss.biz.model.vo.UploadedPart;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.VideoPlayRspVO;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.VideoPrepareCmd;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.VideoStatusRspVO;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.VideoUploadTicket;
import com.quanxiaoha.xiaohashu.oss.biz.model.vo.VodCallbackReqVO;
import com.quanxiaoha.xiaohashu.oss.dto.VideoAssetDTO;

import java.util.List;

/**
 * @description: 视频服务
 **/
public interface VideoService {

    /**
     * 初始化上传：生成 videoKey、调用存储策略、落库媒资
     */
    VideoUploadTicket initUpload(VideoPrepareCmd cmd);

    /**
     * 续签上传凭证
     */
    VideoUploadTicket refreshUpload(String videoKey);

    /**
     * 完成上传
     */
    VideoStatusRspVO completeUpload(String videoKey, String uploadId, List<UploadedPart> parts);

    /**
     * 查询状态
     */
    VideoStatusRspVO getStatus(String videoKey);

    /**
     * 获取播放信息
     */
    VideoPlayRspVO getPlayInfo(String videoKey);

    /**
     * 删除媒资（软删）
     */
    void delete(String videoKey);

    /**
     * 处理 VOD 转码回调，回填状态/时长/封面
     */
    void handleTranscodeCallback(VodCallbackReqVO callback);

    /**
     * 查询单个媒资
     */
    VideoAssetDTO findAsset(String videoKey);

    /**
     * 批量查询媒资
     */
    List<VideoAssetDTO> findAssets(List<String> videoKeys);
}
