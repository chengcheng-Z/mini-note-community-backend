package com.quanxiaoha.xiaohashu.note.biz.rpc;

import com.quanxiaoha.framework.common.response.Response;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

@Component
@Slf4j
public class RelationRpcService {

    @Resource
    private RelationFeignApi relationFeignApi;

    public List<Long> findFollowingUserIds() {
        try {
            Response<List<Long>> response = relationFeignApi.findFollowingUserIds();

            if (Objects.isNull(response) || !response.isSuccess() || Objects.isNull(response.getData())) {
                return Collections.emptyList();
            }

            return response.getData();
        } catch (Exception e) {
            log.error("==> 查询关注作者列表失败", e);
            return Collections.emptyList();
        }
    }
}
