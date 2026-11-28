package com.quanxiaoha.xiaohashu.oss.api;

import com.quanxiaoha.framework.common.response.Response;
import com.quanxiaoha.xiaohashu.oss.constant.ApiConstants;
import com.quanxiaoha.xiaohashu.oss.dto.VideoAssetDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * @description: 视频媒资 RPC
 **/
@FeignClient(name = ApiConstants.SERVICE_NAME, contextId = "ossVideoFeignApi")
public interface VideoFeignApi {

    String PREFIX = "/file/video";

    @PostMapping(PREFIX + "/asset")
    Response<VideoAssetDTO> findVideoAsset(@RequestParam("videoKey") String videoKey);

    @PostMapping(PREFIX + "/assets")
    Response<List<VideoAssetDTO>> findVideoAssets(@RequestBody List<String> videoKeys);
}
