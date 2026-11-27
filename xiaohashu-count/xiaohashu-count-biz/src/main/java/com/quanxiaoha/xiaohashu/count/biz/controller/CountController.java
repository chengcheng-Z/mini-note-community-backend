package com.quanxiaoha.xiaohashu.count.biz.controller;

import com.quanxiaoha.framework.common.response.Response;
import com.quanxiaoha.xiaohashu.count.biz.service.CountService;
import com.quanxiaoha.xiaohashu.count.dto.req.FindNoteCountsReqDTO;
import com.quanxiaoha.xiaohashu.count.dto.rsp.FindNoteCountRspDTO;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * @description: 计数服务接口
 **/
@RestController
@RequestMapping("/count")
public class CountController {

    @Resource
    private CountService countService;

    /**
     * 批量查询笔记计数
     */
    @PostMapping("/note/batch")
    public Response<List<FindNoteCountRspDTO>> findNoteCounts(@RequestBody FindNoteCountsReqDTO findNoteCountsReqDTO) {
        return Response.success(countService.findNoteCounts(findNoteCountsReqDTO.getNoteIds()));
    }
}
