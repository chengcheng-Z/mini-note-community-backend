package com.quanxiaoha.xiaohashu.count.api;

import com.quanxiaoha.framework.common.response.Response;
import com.quanxiaoha.xiaohashu.count.constant.ApiConstants;
import com.quanxiaoha.xiaohashu.count.dto.req.FindNoteCountsReqDTO;
import com.quanxiaoha.xiaohashu.count.dto.rsp.FindNoteCountRspDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;

/**
 * @description: 计数服务 RPC 接口
 **/
@FeignClient(name = ApiConstants.SERVICE_NAME)
public interface CountFeignApi {

    String PREFIX = "/count";

    /**
     * 批量查询笔记计数
     */
    @PostMapping(value = PREFIX + "/note/batch")
    Response<List<FindNoteCountRspDTO>> findNoteCounts(@RequestBody FindNoteCountsReqDTO findNoteCountsReqDTO);
}
