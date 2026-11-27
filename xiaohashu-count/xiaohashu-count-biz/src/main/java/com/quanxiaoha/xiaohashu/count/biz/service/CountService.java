package com.quanxiaoha.xiaohashu.count.biz.service;

import com.quanxiaoha.xiaohashu.count.dto.rsp.FindNoteCountRspDTO;

import java.util.List;

/**
 * @description: 计数服务
 **/
public interface CountService {

    /**
     * 批量查询笔记计数
     */
    List<FindNoteCountRspDTO> findNoteCounts(List<Long> noteIds);
}
