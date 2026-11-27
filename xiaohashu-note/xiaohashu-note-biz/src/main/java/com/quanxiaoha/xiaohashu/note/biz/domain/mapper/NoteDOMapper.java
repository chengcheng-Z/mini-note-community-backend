package com.quanxiaoha.xiaohashu.note.biz.domain.mapper;

import com.quanxiaoha.xiaohashu.note.biz.domain.dataobject.NoteDO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface NoteDOMapper {
    int deleteByPrimaryKey(Long id);

    int insert(NoteDO record);

    int insertSelective(NoteDO record);

    NoteDO selectByPrimaryKey(Long id);

    int updateByPrimaryKeySelective(NoteDO record);

    int updateByPrimaryKey(NoteDO record);


    int updateVisibleOnlyMe(NoteDO noteDO);

    int updateIsTop(NoteDO noteDO);

    List<NoteDO> selectFeed(@Param("creatorId") Long creatorId,
                            @Param("creatorIds") List<Long> creatorIds,
                            @Param("noteType") Integer noteType,
                            @Param("includePrivate") boolean includePrivate,
                            @Param("offset") long offset,
                            @Param("limit") long limit);

    long countFeed(@Param("creatorId") Long creatorId,
                   @Param("creatorIds") List<Long> creatorIds,
                   @Param("noteType") Integer noteType,
                   @Param("includePrivate") boolean includePrivate);

}