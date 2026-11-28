package com.quanxiaoha.xiaohashu.oss.biz.domain.mapper;

import com.quanxiaoha.xiaohashu.oss.biz.domain.dataobject.VideoAssetDO;

import java.util.List;

/**
 * @description: 视频媒资 Mapper
 **/
public interface VideoAssetDOMapper {

    int insertSelective(VideoAssetDO record);

    VideoAssetDO selectByVideoKey(String videoKey);

    List<VideoAssetDO> selectByVideoKeys(List<String> videoKeys);

    VideoAssetDO selectByProviderVideoId(String providerVideoId);

    int updateByVideoKeySelective(VideoAssetDO record);
}
