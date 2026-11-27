package com.quanxiaoha.xiaohashu.count.dto.req;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @description: 批量查询笔记计数
 **/
@Data
@AllArgsConstructor
@NoArgsConstructor
public class FindNoteCountsReqDTO {

    private List<Long> noteIds;
}
