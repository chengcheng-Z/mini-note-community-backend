package com.quanxiaoha.xiaohashu.note.biz.rpc;

import cn.hutool.core.collection.CollUtil;
import com.quanxiaoha.framework.common.response.Response;
import com.quanxiaoha.xiaohashu.count.api.CountFeignApi;
import com.quanxiaoha.xiaohashu.count.dto.req.FindNoteCountsReqDTO;
import com.quanxiaoha.xiaohashu.count.dto.rsp.FindNoteCountRspDTO;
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
 * @description: 计数服务 RPC
 **/
@Component
@Slf4j
public class CountRpcService {

    @Resource
    private CountFeignApi countFeignApi;

    /**
     * 批量查询笔记计数
     */
    public Map<Long, FindNoteCountRspDTO> findNoteCounts(Collection<Long> noteIds) {
        if (CollUtil.isEmpty(noteIds)) {
            return Collections.emptyMap();
        }

        List<Long> distinctNoteIds = new ArrayList<>(new LinkedHashSet<>(
                noteIds.stream().filter(Objects::nonNull).toList()
        ));

        if (distinctNoteIds.isEmpty()) {
            return Collections.emptyMap();
        }

        FindNoteCountsReqDTO reqDTO = new FindNoteCountsReqDTO();
        reqDTO.setNoteIds(distinctNoteIds);

        try {
            Response<List<FindNoteCountRspDTO>> response = countFeignApi.findNoteCounts(reqDTO);

            if (Objects.isNull(response) || !response.isSuccess()
                    || CollUtil.isEmpty(response.getData())) {
                return Collections.emptyMap();
            }

            return response.getData().stream()
                    .filter(Objects::nonNull)
                    .collect(Collectors.toMap(FindNoteCountRspDTO::getNoteId, Function.identity(), (a, b) -> a));
        } catch (Exception e) {
            log.error("==> 批量查询笔记计数失败, noteIds: {}", distinctNoteIds, e);
            return Collections.emptyMap();
        }
    }

    /**
     * 查询单个笔记的点赞数
     */
    public Long findNoteLikeCount(Long noteId) {
        FindNoteCountRspDTO count = findNoteCounts(Collections.singletonList(noteId)).get(noteId);
        return Objects.isNull(count) || Objects.isNull(count.getLikeTotal()) ? 0L : count.getLikeTotal();
    }
}
