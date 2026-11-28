package com.quanxiaoha.xiaohashu.note.biz.rpc;

import cn.hutool.core.collection.CollUtil;
import com.quanxiaoha.framework.common.response.Response;
import com.quanxiaoha.xiaohashu.oss.api.VideoFeignApi;
import com.quanxiaoha.xiaohashu.oss.dto.VideoAssetDTO;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * @description: 视频媒资 RPC
 **/
@Component
@Slf4j
public class VideoRpcService {

    @Resource
    private VideoFeignApi videoFeignApi;

    public VideoAssetDTO find(String videoKey) {
        try {
            Response<VideoAssetDTO> response = videoFeignApi.findVideoAsset(videoKey);
            if (Objects.isNull(response) || !response.isSuccess()) {
                return null;
            }
            return response.getData();
        } catch (Exception e) {
            log.error("==> 查询视频媒资失败, videoKey: {}", videoKey, e);
            return null;
        }
    }

    public Map<String, VideoAssetDTO> findByIds(Collection<String> videoKeys) {
        if (CollUtil.isEmpty(videoKeys)) {
            return Collections.emptyMap();
        }

        try {
            Response<List<VideoAssetDTO>> response =
                    videoFeignApi.findVideoAssets(new ArrayList<>(new LinkedHashSet<>(videoKeys)));
            if (Objects.isNull(response) || !response.isSuccess()
                    || CollUtil.isEmpty(response.getData())) {
                return Collections.emptyMap();
            }
            return response.getData().stream()
                    .collect(Collectors.toMap(VideoAssetDTO::getVideoKey, Function.identity(),
                            (a, b) -> a));
        } catch (Exception e) {
            log.error("==> 批量查询视频媒资失败, videoKeys: {}", videoKeys, e);
            return Collections.emptyMap();
        }
    }
}
