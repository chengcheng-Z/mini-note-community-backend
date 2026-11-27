package com.quanxiaoha.xiaohashu.note.biz.rpc;

import com.quanxiaoha.framework.common.response.Response;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;

import java.util.List;

@FeignClient(name = "xiaohashu-user-relation")
public interface RelationFeignApi {

    @PostMapping("/relation/following/ids")
    Response<List<Long>> findFollowingUserIds();
}
